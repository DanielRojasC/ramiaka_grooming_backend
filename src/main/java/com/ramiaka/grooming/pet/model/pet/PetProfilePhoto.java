package com.ramiaka.grooming.pet.model.pet;

import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.jspecify.annotations.Nullable;

/**
 * Normalizes a pet profile photo to a JPEG or PNG data URL, or null when the value is absent; derives its version and
 * decodes it for the binary endpoint (ADR 0014 / 0022). The raw value is never logged.
 */
public final class PetProfilePhoto {

    static final int MAX_DECODED_BYTES = 262144;
    static final int MAX_VALUE_LENGTH = 360000;
    /** Header limits checked on write (ADR 0024); also the decode guard of {@link PetProfilePhotoThumbnail}. */
    static final int MAX_SIDE_PX = 4096;

    static final long MAX_PIXELS = 16_000_000L;

    /**
     * SQL twin of {@link #versionOf}: must stay byte-for-byte equivalent (PostgreSQL {@code btrim} only strips spaces,
     * hence the space-only blank rule in Java).
     */
    static final String VERSION_SQL = "case when btrim(profile_photo_url) = '' then null"
            + " else left(encode(sha256(convert_to(profile_photo_url, 'UTF8')), 'hex'), 16) end";

    private static final int VERSION_LENGTH = 16;
    private static final String JPEG_PREFIX = "data:image/jpeg;base64,";
    private static final String PNG_PREFIX = "data:image/png;base64,";
    private static final String JPEG_MEDIA_TYPE = "image/jpeg";
    private static final String PNG_MEDIA_TYPE = "image/png";
    private static final byte[] JPEG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MAGIC = {(byte) 0x89, 0x50, 0x4E, 0x47};
    private static final Pattern STANDARD_BASE64 = Pattern.compile("^[A-Za-z0-9+/]+={0,2}$");
    private static final String FIELD = "profilePhotoUrl";
    private static final String MESSAGE = "La foto de perfil debe ser una imagen JPEG o PNG de hasta 256 KB.";

    private PetProfilePhoto() {}

    static @Nullable String normalize(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.length() > MAX_VALUE_LENGTH) {
            throw invalid();
        }
        byte[] magic;
        String mediaType;
        String payload;
        if (value.startsWith(JPEG_PREFIX)) {
            magic = JPEG_MAGIC;
            mediaType = JPEG_MEDIA_TYPE;
            payload = value.substring(JPEG_PREFIX.length());
        } else if (value.startsWith(PNG_PREFIX)) {
            magic = PNG_MAGIC;
            mediaType = PNG_MEDIA_TYPE;
            payload = value.substring(PNG_PREFIX.length());
        } else {
            throw invalid();
        }
        if (!isStandardBase64(payload)) {
            throw invalid();
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(payload);
        } catch (IllegalArgumentException ex) {
            throw invalid();
        }
        if (decoded.length == 0 || decoded.length > MAX_DECODED_BYTES || !startsWith(decoded, magic)) {
            throw invalid();
        }
        if (!hasReadableHeaderWithinLimits(mediaType, decoded)) {
            throw invalid();
        }
        return value;
    }

    /** At most {@value #MAX_SIDE_PX} px per side and {@value #MAX_PIXELS} pixels in total. */
    static boolean withinDimensionLimits(int width, int height) {
        return width > 0
                && height > 0
                && width <= MAX_SIDE_PX
                && height <= MAX_SIDE_PX
                && (long) width * height <= MAX_PIXELS;
    }

    /** Reads only the header (no pixel decoding) with the reader of the declared type. */
    private static boolean hasReadableHeaderWithinLimits(String mediaType, byte[] content) {
        var readers = ImageIO.getImageReadersByMIMEType(mediaType);
        if (!readers.hasNext()) {
            return false;
        }
        ImageReader reader = readers.next();
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(content))) {
            reader.setInput(input, true, true);
            return withinDimensionLimits(reader.getWidth(0), reader.getHeight(0));
        } catch (IOException | RuntimeException ex) {
            return false;
        } finally {
            reader.dispose();
        }
    }

    /**
     * Opaque version of a stored photo: the first 16 lowercase hex characters of the SHA-256 of its UTF-8 bytes, or
     * {@code null} when there is no photo. Same result as {@link #VERSION_SQL}.
     */
    public static @Nullable String versionOf(@Nullable String value) {
        if (value == null || value.chars().allMatch(c -> c == ' ')) {
            return null;
        }
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, VERSION_LENGTH);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }

    /**
     * Decodes a stored data URL. Empty when there is no photo or the stored value is not a recognizable JPEG/PNG data
     * URL with valid base64 (legacy data).
     */
    public static Optional<Image> decode(@Nullable String value) {
        if (value == null) {
            return Optional.empty();
        }
        String mediaType;
        String payload;
        if (value.startsWith(JPEG_PREFIX)) {
            mediaType = JPEG_MEDIA_TYPE;
            payload = value.substring(JPEG_PREFIX.length());
        } else if (value.startsWith(PNG_PREFIX)) {
            mediaType = PNG_MEDIA_TYPE;
            payload = value.substring(PNG_PREFIX.length());
        } else {
            return Optional.empty();
        }
        try {
            var content = Base64.getDecoder().decode(payload);
            return content.length == 0 ? Optional.empty() : Optional.of(new Image(mediaType, content));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private static boolean isStandardBase64(String payload) {
        return payload.length() % 4 == 0 && STANDARD_BASE64.matcher(payload).matches();
    }

    private static boolean startsWith(byte[] decoded, byte[] magic) {
        if (decoded.length < magic.length) {
            return false;
        }
        for (var i = 0; i < magic.length; i++) {
            if (decoded[i] != magic[i]) {
                return false;
            }
        }
        return true;
    }

    private static InvalidRequestException invalid() {
        return new InvalidRequestException(FIELD, "INVALID_FORMAT", MESSAGE);
    }

    /** Decoded photo bytes and their media type ({@code image/jpeg} or {@code image/png}). */
    public record Image(String mediaType, byte[] content) {}
}

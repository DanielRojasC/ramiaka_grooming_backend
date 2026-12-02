package com.ramiaka.grooming.pet.model.pet;

import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
import java.util.Base64;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Normalizes a pet profile photo to a JPEG or PNG data URL, or null when the value is absent.
 * The raw value is never logged.
 */
final class PetProfilePhoto {

    static final int MAX_DECODED_BYTES = 262144;
    static final int MAX_VALUE_LENGTH = 360000;

    private static final String JPEG_PREFIX = "data:image/jpeg;base64,";
    private static final String PNG_PREFIX = "data:image/png;base64,";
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
        String payload;
        if (value.startsWith(JPEG_PREFIX)) {
            magic = JPEG_MAGIC;
            payload = value.substring(JPEG_PREFIX.length());
        } else if (value.startsWith(PNG_PREFIX)) {
            magic = PNG_MAGIC;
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
        return value;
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
}

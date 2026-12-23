package com.ramiaka.grooming.pet.model.pet;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Optional;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;

/**
 * Renders the {@code size=thumb} variant of a profile photo (ADR 0024): a JPEG whose shorter side is at most
 * {@value #TARGET_SHORT_SIDE} px, never upscaled, with the original aspect ratio and alpha flattened on white. Works
 * only in memory (no ImageIO disk cache) and never logs or exposes the content.
 */
public final class PetProfilePhotoThumbnail {

    static final int TARGET_SHORT_SIDE = 160;
    /** Keeps a thumbnail of an elongated image from being much larger than a square one. */
    static final int MAX_ASPECT_RATIO = 4;
    /**
     * Progressive JPEGs keep every DCT coefficient in memory regardless of subsampling, so only small ones are
     * decoded.
     */
    static final long MAX_PROGRESSIVE_JPEG_PIXELS = 2_000_000L;

    private static final String JPEG_MEDIA_TYPE = "image/jpeg";
    private static final float JPEG_QUALITY = 0.8f;

    private PetProfilePhotoThumbnail() {}

    /**
     * Thumbnail of a decoded profile photo, or empty when it cannot be produced safely: no reader for its media type,
     * header outside the write limits of {@link PetProfilePhoto} (4096 px per side, 16 MP), aspect ratio above
     * {@value #MAX_ASPECT_RATIO}:1, or a progressive JPEG above {@value #MAX_PROGRESSIVE_JPEG_PIXELS} pixels.
     *
     * @throws IOException when the image is malformed or the encoder fails
     */
    public static Optional<PetProfilePhoto.Image> render(PetProfilePhoto.Image photo) throws IOException {
        var source = decodeSubsampled(photo);
        if (source.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new PetProfilePhoto.Image(JPEG_MEDIA_TYPE, encodeJpeg(source.get())));
    }

    private static Optional<BufferedImage> decodeSubsampled(PetProfilePhoto.Image photo) throws IOException {
        var readers = ImageIO.getImageReadersByMIMEType(photo.mediaType());
        if (!readers.hasNext()) {
            return Optional.empty();
        }
        ImageReader reader = readers.next();
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(photo.content()))) {
            reader.setInput(input, true, true);
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            if (!PetProfilePhoto.withinDimensionLimits(width, height)) {
                return Optional.empty();
            }
            int shortSide = Math.min(width, height);
            int longSide = Math.max(width, height);
            if (longSide > shortSide * MAX_ASPECT_RATIO) {
                return Optional.empty();
            }
            if (JPEG_MEDIA_TYPE.equals(photo.mediaType())
                    && (long) width * height > MAX_PROGRESSIVE_JPEG_PIXELS
                    && isProgressiveJpeg(photo.content())) {
                return Optional.empty();
            }
            int targetShort = Math.min(TARGET_SHORT_SIDE, shortSide);
            // Decodes the shorter side at [target, 2 × target] px instead of full size.
            int subsampling = Math.max(1, Math.ceilDiv(shortSide, 2 * targetShort));
            var param = reader.getDefaultReadParam();
            param.setSourceSubsampling(subsampling, subsampling, 0, 0);
            var decoded = reader.read(0, param);
            return Optional.of(
                    scale(decoded, targetWidth(width, height, targetShort), targetHeight(width, height, targetShort)));
        } finally {
            reader.dispose();
        }
    }

    /**
     * Walks the JPEG markers up to the first scan looking for a progressive frame header (SOF2, SOF6, SOF10, SOF14).
     * An unparseable stream counts as progressive so it is not decoded.
     */
    private static boolean isProgressiveJpeg(byte[] content) {
        var offset = 2;
        while (offset + 3 < content.length) {
            if ((content[offset] & 0xFF) != 0xFF) {
                return true;
            }
            int marker = content[offset + 1] & 0xFF;
            if (marker == 0xFF) {
                offset++;
                continue;
            }
            switch (marker) {
                case 0xC2, 0xC6, 0xCA, 0xCE -> {
                    return true;
                }
                case 0xC0, 0xC1, 0xC3, 0xC5, 0xC7, 0xC9, 0xCB, 0xCD, 0xDA -> {
                    return false;
                }
                default -> {}
            }
            if (marker == 0x01 || (marker >= 0xD0 && marker <= 0xD8)) {
                offset += 2;
                continue;
            }
            int length = ((content[offset + 2] & 0xFF) << 8) | (content[offset + 3] & 0xFF);
            if (length < 2) {
                return true;
            }
            offset += 2 + length;
        }
        return true;
    }

    /** Progressive bilinear halving down to the target; every step draws on an opaque white RGB canvas. */
    private static BufferedImage scale(BufferedImage source, int targetWidth, int targetHeight) {
        var current = source;
        do {
            int width = Math.max(targetWidth, current.getWidth() / 2);
            int height = Math.max(targetHeight, current.getHeight() / 2);
            current = drawOnWhite(current, width, height);
        } while (current.getWidth() != targetWidth || current.getHeight() != targetHeight);
        return current;
    }

    private static BufferedImage drawOnWhite(BufferedImage source, int width, int height) {
        var target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var graphics = target.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }

    /** Baseline JPEG without metadata: no EXIF or comments, only the encoder's default JFIF header. */
    private static byte[] encodeJpeg(BufferedImage image) throws IOException {
        var writers = ImageIO.getImageWritersByMIMEType(JPEG_MEDIA_TYPE);
        if (!writers.hasNext()) {
            throw new IOException("No JPEG writer available");
        }
        ImageWriter writer = writers.next();
        var output = new ByteArrayOutputStream();
        try (var stream = new MemoryCacheImageOutputStream(output)) {
            var param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(JPEG_QUALITY);
            writer.setOutput(stream);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
        return output.toByteArray();
    }

    private static int targetWidth(int width, int height, int targetShort) {
        return width <= height ? targetShort : scaledLongSide(width, height, targetShort);
    }

    private static int targetHeight(int width, int height, int targetShort) {
        return width <= height ? scaledLongSide(height, width, targetShort) : targetShort;
    }

    private static int scaledLongSide(int longSide, int shortSide, int targetShort) {
        return (int) Math.max(1, Math.round((double) longSide * targetShort / shortSide));
    }
}

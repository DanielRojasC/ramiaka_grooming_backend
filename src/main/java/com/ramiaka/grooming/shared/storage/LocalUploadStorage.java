package com.ramiaka.grooming.shared.storage;

import com.ramiaka.grooming.shared.error.enums.CommonError;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * MVP local disk storage for session photos. Persists relative paths under
 * {@code ramiaka.uploads.base-dir}; full S3/media module is deferred.
 */
@Component
public class LocalUploadStorage {

    private final Path baseDir;

    public LocalUploadStorage(LocalUploadProperties properties) {
        this.baseDir = Path.of(properties.getBaseDir()).toAbsolutePath().normalize();
    }

    /**
     * Stores bytes under {@code relativeDir/filePrefix-<uuid>.ext} and returns the relative
     * path (forward slashes) to persist in {@code photo_url}.
     */
    public String store(String relativeDir, String filePrefix, String extension, InputStream content)
            throws IOException {
        var safeExt = sanitizeExtension(extension);
        var relative = relativeDir.replace('\\', '/') + "/" + filePrefix + "-" + UUID.randomUUID() + "." + safeExt;
        var target = baseDir.resolve(relative).normalize();
        if (!target.startsWith(baseDir)) {
            throw new IllegalArgumentException("Upload path escapes base directory");
        }
        Files.createDirectories(target.getParent());
        Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
        return relative;
    }

    public void deleteQuietly(String relativePath) {
        try {
            var target = baseDir.resolve(relativePath).normalize();
            if (target.startsWith(baseDir)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
            // best-effort cleanup after a failed transaction
        }
    }

    public static void requireJpegOrPng(byte[] header, String declaredContentType) {
        var type = declaredContentType == null ? "" : declaredContentType.toLowerCase(Locale.ROOT);
        boolean jpegHeader = header.length >= 3
                && (header[0] & 0xFF) == 0xFF
                && (header[1] & 0xFF) == 0xD8
                && (header[2] & 0xFF) == 0xFF;
        boolean pngHeader = header.length >= 8
                && (header[0] & 0xFF) == 0x89
                && header[1] == 0x50
                && header[2] == 0x4E
                && header[3] == 0x47;
        boolean jpegType = type.contains("jpeg") || type.contains("jpg");
        boolean pngType = type.contains("png");
        if ((jpegHeader && (jpegType || type.isBlank())) || (pngHeader && (pngType || type.isBlank()))) {
            return;
        }
        if (jpegHeader || pngHeader) {
            return;
        }
        throw new BusinessRuleException(CommonError.UNSUPPORTED_MEDIA_TYPE);
    }

    public static String extensionFor(byte[] header) {
        if (header.length >= 8
                && (header[0] & 0xFF) == 0x89
                && header[1] == 0x50
                && header[2] == 0x4E
                && header[3] == 0x47) {
            return "png";
        }
        return "jpg";
    }

    private static String sanitizeExtension(String extension) {
        var ext = extension == null ? "jpg" : extension.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        if (ext.isEmpty()) {
            return "jpg";
        }
        return ext;
    }
}

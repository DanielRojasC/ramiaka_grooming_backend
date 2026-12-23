package com.ramiaka.grooming.pet.service.impl;

import com.ramiaka.grooming.pet.controller.dto.PetProfilePhotoThumbnailResponse;
import com.ramiaka.grooming.pet.controller.dto.PetProfilePhotoThumbnailResponse.Busy;
import com.ramiaka.grooming.pet.controller.dto.PetProfilePhotoThumbnailResponse.Generated;
import com.ramiaka.grooming.pet.controller.dto.PetProfilePhotoThumbnailResponse.Unavailable;
import com.ramiaka.grooming.pet.model.pet.PetProfilePhoto;
import com.ramiaka.grooming.pet.model.pet.PetProfilePhotoThumbnail;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * In-memory LRU of profile photo thumbnails keyed by the full SHA-256 of the photo bytes (ADR 0024), bounded by
 * {@value #MAX_ENTRIES} entries and {@value #MAX_BYTES} bytes of thumbnails. Content-addressed keys never need
 * invalidation. Each key is rendered by a single task even under concurrent requests, and at most
 * {@value #MAX_CONCURRENT_RENDERS} renders run at once.
 *
 * <p>{@link Generated} and {@link Unavailable} are remembered. {@link Busy} (no render slot, wait timeout,
 * interruption or an {@link Error} in the render) is never cached, so a later request retries.
 */
@Component
class PetProfilePhotoThumbnailCache {

    static final int MAX_ENTRIES = 512;
    static final long MAX_BYTES = 16L * 1024 * 1024;
    static final int MAX_CONCURRENT_RENDERS = 2;
    static final long RENDER_SLOT_TIMEOUT_MILLIS = 2_000;
    static final long RESULT_TIMEOUT_MILLIS = 5_000;

    private static final Logger log = LoggerFactory.getLogger(PetProfilePhotoThumbnailCache.class);
    private static final Busy BUSY = new Busy();
    private static final Unavailable UNAVAILABLE = new Unavailable();

    private final Semaphore renderSlots = new Semaphore(MAX_CONCURRENT_RENDERS, true);
    /** Access-ordered; guarded by itself. */
    private final LinkedHashMap<String, Entry> entries = new LinkedHashMap<>(64, 0.75f, true);
    /** Bytes of the {@link Generated} thumbnails currently in {@link #entries}; guarded by {@link #entries}. */
    private long cachedBytes;

    PetProfilePhotoThumbnailResponse thumbnailOf(PetProfilePhoto.Image photo) {
        var key = sha256Hex(photo.content());
        Entry entry;
        var owner = false;
        synchronized (entries) {
            entry = entries.get(key);
            if (entry == null) {
                entry = new Entry(new FutureTask<>(() -> render(photo)));
                entries.put(key, entry);
                owner = true;
            }
        }
        if (owner) {
            entry.task.run();
            settle(key, entry);
        }
        try {
            return entry.task.get(RESULT_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            return BUSY;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return BUSY;
        } catch (ExecutionException ex) {
            if (owner) {
                log.warn("Profile photo thumbnail render failed with an error; serving the original uncached");
            }
            return BUSY;
        }
    }

    /** Keeps a finished task only when its outcome is permanent, then trims the cache to its bounds. */
    private void settle(String key, Entry entry) {
        var task = entry.task;
        synchronized (entries) {
            var keep = task.state() == Future.State.SUCCESS && !(task.resultNow() instanceof Busy);
            if (!keep) {
                entries.remove(key, entry);
                return;
            }
            if (task.resultNow() instanceof Generated generated && entries.get(key) == entry) {
                entry.bytes = generated.content().length;
                cachedBytes += entry.bytes;
            }
            var eldest = entries.values().iterator();
            while ((entries.size() > MAX_ENTRIES || cachedBytes > MAX_BYTES) && eldest.hasNext()) {
                cachedBytes -= eldest.next().bytes;
                eldest.remove();
            }
        }
    }

    private PetProfilePhotoThumbnailResponse render(PetProfilePhoto.Image photo) {
        try {
            if (!renderSlots.tryAcquire(RENDER_SLOT_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)) {
                return BUSY;
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return BUSY;
        }
        try {
            var thumbnail = PetProfilePhotoThumbnail.render(photo);
            if (thumbnail.isEmpty()) {
                log.warn("Profile photo thumbnail skipped (unsupported or oversized image); serving the original");
                return UNAVAILABLE;
            }
            return new Generated(thumbnail.get().content());
        } catch (IOException | RuntimeException ex) {
            log.warn(
                    "Profile photo thumbnail failed ({}); serving the original",
                    ex.getClass().getSimpleName());
            return UNAVAILABLE;
        } finally {
            renderSlots.release();
        }
    }

    private static String sha256Hex(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }

    private static final class Entry {

        private final FutureTask<PetProfilePhotoThumbnailResponse> task;
        /** Size of a cached {@link Generated} thumbnail; 0 while rendering or when unavailable. */
        private long bytes;

        private Entry(FutureTask<PetProfilePhotoThumbnailResponse> task) {
            this.task = task;
        }
    }
}

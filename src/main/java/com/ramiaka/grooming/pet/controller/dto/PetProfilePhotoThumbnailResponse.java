package com.ramiaka.grooming.pet.controller.dto;

/** Outcome of the {@code size=thumb} variant of a profile photo (ADR 0024). */
public sealed interface PetProfilePhotoThumbnailResponse {

    /** JPEG thumbnail, served with the {@code "<version>-thumb"} ETag. */
    record Generated(byte[] content) implements PetProfilePhotoThumbnailResponse {}

    /** Permanent: the photo cannot be thumbnailed; the original is served with the thumb ETag. */
    record Unavailable() implements PetProfilePhotoThumbnailResponse {}

    /** Transient (busy, timed out, interrupted or crashed); the original is served without ETag and not stored. */
    record Busy() implements PetProfilePhotoThumbnailResponse {}
}

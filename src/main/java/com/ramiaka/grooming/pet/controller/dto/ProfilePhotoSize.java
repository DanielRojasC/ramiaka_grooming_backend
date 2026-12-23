package com.ramiaka.grooming.pet.controller.dto;

/** {@code size} query parameter of {@code GET /pets/{id}/profile-photo} (ADR 0024): {@code original|thumb}. */
public enum ProfilePhotoSize {
    ORIGINAL("original"),
    THUMB("thumb");

    private final String value;

    ProfilePhotoSize(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    /** @throws IllegalArgumentException when {@code value} is not exactly {@code original} or {@code thumb} */
    public static ProfilePhotoSize fromValue(String value) {
        for (var size : values()) {
            if (size.value.equals(value)) {
                return size;
            }
        }
        throw new IllegalArgumentException("Unknown profile photo size");
    }
}

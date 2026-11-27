package com.ramiaka.grooming.client;

import org.jspecify.annotations.Nullable;

public record ClientSnapshot(
        Long id,
        String firstName,
        String lastName,
        Long documentTypeId,
        String documentNumber,
        String primaryPhone,
        @Nullable String secondaryPhone,
        @Nullable String email,
        String address,
        @Nullable String neighborhood,
        String city,
        @Nullable String notes,
        boolean active) {}

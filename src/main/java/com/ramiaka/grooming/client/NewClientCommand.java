package com.ramiaka.grooming.client;

import org.jspecify.annotations.Nullable;

public record NewClientCommand(
        String firstName,
        String lastName,
        Long documentTypeId,
        String documentNumber,
        String primaryPhone,
        @Nullable String secondaryPhone,
        @Nullable String email,
        String address,
        @Nullable String neighborhood,
        @Nullable String city,
        @Nullable String notes,
        boolean confirmDuplicate) {}

package com.ramiaka.grooming.client.controller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** Full replacement of the editable client fields; optional {@code null} values clear the stored one. */
public record UpdateClientRequest(
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        @NotNull Long documentTypeId,
        @NotBlank @Size(max = 30) String documentNumber,
        @NotBlank @Size(max = 20) String primaryPhone,
        @Nullable @Size(max = 20) String secondaryPhone,
        @Nullable @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 200) String address,
        @Nullable @Size(max = 100) String neighborhood,
        @Nullable @Size(max = 100) String city,
        @Nullable String notes,
        @NotBlank String version) {}

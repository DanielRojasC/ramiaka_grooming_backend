package com.ramiaka.grooming.registration.controller.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record RegisterClientWithPetsRequest(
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
        boolean confirmDuplicate,
        @NotEmpty List<@Valid RegisterPetRequest> pets) {}

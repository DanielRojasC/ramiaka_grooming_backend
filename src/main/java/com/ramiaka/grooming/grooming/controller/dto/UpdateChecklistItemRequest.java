package com.ramiaka.grooming.grooming.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public record UpdateChecklistItemRequest(
        @NotNull Boolean done,
        @NotNull Boolean skipped,
        @Nullable @Size(max = 4000) String notes,
        @NotBlank String version) {}

package com.ramiaka.grooming.scheduling.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public record NoShowAppointmentRequest(
        @NotBlank String version,
        @Nullable @Size(max = 2000) String notes) {}

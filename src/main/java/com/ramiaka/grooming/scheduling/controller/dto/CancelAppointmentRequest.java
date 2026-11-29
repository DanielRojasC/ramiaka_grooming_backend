package com.ramiaka.grooming.scheduling.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

public record CancelAppointmentRequest(
        @NotBlank String version,
        @Nullable Long cancellationReasonId,
        @Nullable @Size(max = 2000) String cancellationNotes) {}

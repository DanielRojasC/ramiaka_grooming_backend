package com.ramiaka.grooming.admission.controller.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record CreateAdmissionRequest(
        @NotNull Long petId,
        @Nullable Long appointmentId,
        @Nullable Long serviceCategoryId,
        @Nullable Instant receivedAt) {}

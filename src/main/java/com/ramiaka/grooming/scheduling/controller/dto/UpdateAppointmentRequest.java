package com.ramiaka.grooming.scheduling.controller.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import org.jspecify.annotations.Nullable;

public record UpdateAppointmentRequest(
        @NotBlank String version,
        @NotNull Long serviceCategoryId,
        @NotNull LocalDate scheduledDate,
        @NotNull LocalTime startTime,
        @Nullable LocalTime endTime,
        @Nullable @Min(5) @Max(480) Short estimatedDurationMin,
        @Nullable @Size(max = 2000) String notes,
        @Nullable Boolean allowOverlap) {}

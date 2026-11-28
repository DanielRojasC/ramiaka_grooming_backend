package com.ramiaka.grooming.discharge.controller.dto;

import com.ramiaka.grooming.discharge.model.discharge.enums.SessionBehavior;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

public record UpdateDischargeRequest(
        @NotNull Instant deliveredAt,
        @NotBlank @Size(max = 120) String receivedByName,
        @Nullable @Size(max = 30) String receivedByDocument,
        @NotNull SessionBehavior sessionBehavior,
        @Nullable @Size(max = 4000) String behaviorNotes,
        boolean sensitiveDrying,
        boolean sensitiveNailTrim,
        boolean sensitivePaws,
        boolean sensitiveFaceEars,
        @Nullable @Size(max = 4000) String findingsDuringService,
        @Nullable @Size(max = 120) String brushingFrequency,
        @Nullable LocalDate nextAppointmentSuggested,
        boolean vetSuggestion,
        @Nullable @Size(max = 4000) String vetSuggestionReason,
        @Nullable @Size(max = 4000) String otherObservations,
        @Nullable Long careRecommendationId,
        @Nullable @Size(max = 4000) String finalStyleNotes,
        @Nullable @Size(max = 4000) String notes,
        @NotBlank String version) {}

package com.ramiaka.grooming.grooming.controller.dto;

import com.ramiaka.grooming.grooming.model.session.GroomingSession;
import com.ramiaka.grooming.grooming.model.session.enums.GroomingSessionStatus;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record GroomingSessionSummaryResponse(
        Long id,
        Long admissionId,
        Long appointmentId,
        Long petId,
        String petName,
        Long clientId,
        String clientName,
        Long serviceCategoryId,
        @Nullable String serviceCategoryName,
        GroomingSessionStatus status,
        String statusName,
        Instant startedAt,
        long completedSteps,
        long totalSteps,
        String version,
        List<String> allowedActions) {

    public static GroomingSessionSummaryResponse from(
            GroomingSession session,
            String petName,
            long clientId,
            String clientName,
            @Nullable String serviceCategoryName,
            long completedSteps,
            long totalSteps) {
        return new GroomingSessionSummaryResponse(
                session.getId(),
                session.getAdmissionId(),
                session.getAppointmentId(),
                session.getPetId(),
                petName,
                clientId,
                clientName,
                session.getServiceCategoryId(),
                serviceCategoryName,
                session.apiStatus(),
                session.requireStatus().getName(),
                session.getStartedAt(),
                completedSteps,
                totalSteps,
                session.versionToken(),
                allowedActionsFor(session));
    }

    private static List<String> allowedActionsFor(GroomingSession session) {
        var status = session.apiStatus();
        if (status == GroomingSessionStatus.FINISHED || status == GroomingSessionStatus.CANCELLED) {
            return List.of();
        }
        return List.of("FINISH");
    }
}

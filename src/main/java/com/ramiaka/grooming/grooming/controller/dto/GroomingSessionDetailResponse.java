package com.ramiaka.grooming.grooming.controller.dto;

import com.ramiaka.grooming.grooming.model.session.GroomingSession;
import com.ramiaka.grooming.grooming.model.session.enums.GroomingSessionStatus;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record GroomingSessionDetailResponse(
        Long id,
        Long admissionId,
        Long appointmentId,
        Long petId,
        String petName,
        @Nullable String profilePhotoUrl,
        Long clientId,
        String clientName,
        Long serviceCategoryId,
        @Nullable String serviceCategoryName,
        GroomingSessionStatus status,
        String statusName,
        Instant startedAt,
        @Nullable Instant finishedAt,
        @Nullable String notes,
        String version,
        List<SessionChecklistItemResponse> checklist,
        List<String> allowedActions) {

    public static GroomingSessionDetailResponse from(
            GroomingSession session,
            String petName,
            @Nullable String profilePhotoUrl,
            long clientId,
            String clientName,
            @Nullable String serviceCategoryName,
            List<SessionChecklistItemResponse> checklist) {
        return new GroomingSessionDetailResponse(
                session.getId(),
                session.getAdmissionId(),
                session.getAppointmentId(),
                session.getPetId(),
                petName,
                profilePhotoUrl,
                clientId,
                clientName,
                session.getServiceCategoryId(),
                serviceCategoryName,
                session.apiStatus(),
                session.requireStatus().getName(),
                session.getStartedAt(),
                session.getFinishedAt(),
                session.getNotes(),
                session.versionToken(),
                checklist,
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

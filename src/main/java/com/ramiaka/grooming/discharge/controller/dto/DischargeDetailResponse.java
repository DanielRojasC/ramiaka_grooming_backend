package com.ramiaka.grooming.discharge.controller.dto;

import com.ramiaka.grooming.discharge.model.discharge.Discharge;
import com.ramiaka.grooming.discharge.model.discharge.enums.DischargeAction;
import com.ramiaka.grooming.discharge.model.discharge.enums.DischargeStatus;
import com.ramiaka.grooming.discharge.model.discharge.enums.SessionBehavior;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record DischargeDetailResponse(
        Long id,
        Long groomingSessionId,
        Long admissionId,
        Long appointmentId,
        Long petId,
        String petName,
        @Nullable String profilePhotoUrl,
        Long clientId,
        String clientName,
        @Nullable Long stylistUserId,
        DischargeStatus status,
        String statusName,
        Instant deliveredAt,
        String receivedByName,
        @Nullable String receivedByDocument,
        SessionBehavior sessionBehavior,
        @Nullable String behaviorNotes,
        boolean sensitiveDrying,
        boolean sensitiveNailTrim,
        boolean sensitivePaws,
        boolean sensitiveFaceEars,
        @Nullable String findingsDuringService,
        @Nullable String brushingFrequency,
        @Nullable LocalDate nextAppointmentSuggested,
        boolean vetSuggestion,
        @Nullable String vetSuggestionReason,
        @Nullable String otherObservations,
        @Nullable Long careRecommendationId,
        @Nullable String careRecommendationName,
        @Nullable String finalStyleNotes,
        boolean ownerAccepted,
        @Nullable Instant acceptedAt,
        @Nullable String notes,
        Instant createdAt,
        String version,
        List<DischargeAction> allowedActions) {

    public static DischargeDetailResponse from(
            Discharge discharge,
            long admissionId,
            String petName,
            @Nullable String profilePhotoUrl,
            long clientId,
            String clientName) {
        var care = discharge.getCareRecommendation();
        return new DischargeDetailResponse(
                discharge.getId(),
                discharge.getGroomingSessionId(),
                admissionId,
                discharge.getAppointmentId(),
                discharge.getPetId(),
                petName,
                profilePhotoUrl,
                clientId,
                clientName,
                discharge.getStylistUserId(),
                discharge.apiStatus(),
                discharge.requireStatus().getName(),
                discharge.getDeliveredAt(),
                discharge.getReceivedByName(),
                discharge.getReceivedByDocument(),
                discharge.getSessionBehavior(),
                discharge.getBehaviorNotes(),
                discharge.isSensitiveDrying(),
                discharge.isSensitiveNailTrim(),
                discharge.isSensitivePaws(),
                discharge.isSensitiveFaceEars(),
                discharge.getFindingsDuringService(),
                discharge.getBrushingFrequency(),
                discharge.getNextAppointmentSuggested(),
                discharge.isVetSuggestion(),
                discharge.getVetSuggestionReason(),
                discharge.getOtherObservations(),
                care != null ? care.getId() : null,
                care != null ? care.getName() : null,
                discharge.getFinalStyleNotes(),
                discharge.isOwnerAccepted(),
                discharge.getAcceptedAt(),
                discharge.getNotes(),
                discharge.getCreatedAt(),
                discharge.versionToken(),
                discharge.allowedActions());
    }
}

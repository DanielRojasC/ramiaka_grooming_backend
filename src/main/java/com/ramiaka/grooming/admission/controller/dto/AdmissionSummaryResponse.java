package com.ramiaka.grooming.admission.controller.dto;

import com.ramiaka.grooming.admission.model.admission.Admission;
import com.ramiaka.grooming.admission.model.admission.enums.AdmissionAction;
import com.ramiaka.grooming.admission.model.admission.enums.AdmissionStatus;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record AdmissionSummaryResponse(
        Long id,
        Long petId,
        String petName,
        Long clientId,
        String clientName,
        Instant receivedAt,
        AdmissionStatus status,
        String statusName,
        @Nullable Long triageDecisionId,
        @Nullable String triageDecisionName,
        String version,
        List<AdmissionAction> allowedActions) {

    public static AdmissionSummaryResponse from(Admission admission, String petName, String clientName) {
        var triage = admission.requireTriageDecision();
        return new AdmissionSummaryResponse(
                admission.getId(),
                admission.getPetId(),
                petName,
                admission.getClientId(),
                clientName,
                admission.getReceivedAt(),
                admission.apiStatus(),
                admission.requireStatus().getName(),
                triage.getId(),
                triage.getName(),
                admission.versionToken(),
                List.copyOf(admission.allowedActions()));
    }
}

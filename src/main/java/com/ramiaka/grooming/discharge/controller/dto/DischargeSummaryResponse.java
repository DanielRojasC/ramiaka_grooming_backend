package com.ramiaka.grooming.discharge.controller.dto;

import com.ramiaka.grooming.discharge.model.discharge.Discharge;
import com.ramiaka.grooming.discharge.model.discharge.enums.DischargeAction;
import com.ramiaka.grooming.discharge.model.discharge.enums.DischargeStatus;
import java.time.Instant;
import java.util.List;

public record DischargeSummaryResponse(
        Long id,
        Long groomingSessionId,
        Long admissionId,
        Long petId,
        String petName,
        Long clientId,
        String clientName,
        Instant deliveredAt,
        DischargeStatus status,
        String statusName,
        String receivedByName,
        String version,
        List<DischargeAction> allowedActions) {

    public static DischargeSummaryResponse from(
            Discharge discharge, long admissionId, String petName, long clientId, String clientName) {
        return new DischargeSummaryResponse(
                discharge.getId(),
                discharge.getGroomingSessionId(),
                admissionId,
                discharge.getPetId(),
                petName,
                clientId,
                clientName,
                discharge.getDeliveredAt(),
                discharge.apiStatus(),
                discharge.requireStatus().getName(),
                discharge.getReceivedByName(),
                discharge.versionToken(),
                discharge.allowedActions());
    }
}

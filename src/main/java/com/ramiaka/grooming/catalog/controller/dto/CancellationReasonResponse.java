package com.ramiaka.grooming.catalog.controller.dto;

import com.ramiaka.grooming.catalog.model.cancellationreason.CancellationReason;

public record CancellationReasonResponse(Long id, String name, boolean active) {

    public static CancellationReasonResponse from(CancellationReason reason) {
        return new CancellationReasonResponse(reason.getId(), reason.getName(), reason.isActive());
    }
}

package com.ramiaka.grooming.catalog.controller.dto;

import com.ramiaka.grooming.catalog.model.triagedecision.TriageDecision;

public record TriageDecisionResponse(Long id, String name, boolean active) {

    public static TriageDecisionResponse from(TriageDecision decision) {
        return new TriageDecisionResponse(decision.getId(), decision.getName(), decision.isActive());
    }
}

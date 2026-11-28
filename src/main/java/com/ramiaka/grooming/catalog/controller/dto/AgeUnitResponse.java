package com.ramiaka.grooming.catalog.controller.dto;

import com.ramiaka.grooming.catalog.model.ageunit.AgeUnit;

public record AgeUnitResponse(Long id, String name, boolean active) {

    public static AgeUnitResponse from(AgeUnit ageUnit) {
        return new AgeUnitResponse(ageUnit.getId(), ageUnit.getName(), ageUnit.isActive());
    }
}

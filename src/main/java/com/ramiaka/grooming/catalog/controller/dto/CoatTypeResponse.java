package com.ramiaka.grooming.catalog.controller.dto;

import com.ramiaka.grooming.catalog.model.coattype.CoatType;

public record CoatTypeResponse(Long id, String name, boolean active) {

    public static CoatTypeResponse from(CoatType coatType) {
        return new CoatTypeResponse(coatType.getId(), coatType.getName(), coatType.isActive());
    }
}

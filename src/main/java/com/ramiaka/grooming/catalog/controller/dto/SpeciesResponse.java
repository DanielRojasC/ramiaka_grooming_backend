package com.ramiaka.grooming.catalog.controller.dto;

import com.ramiaka.grooming.catalog.model.species.Species;

public record SpeciesResponse(Long id, String code, String name, boolean active) {

    public static SpeciesResponse from(Species species) {
        return new SpeciesResponse(species.getId(), species.getCode(), species.getName(), species.isActive());
    }
}

package com.ramiaka.grooming.catalog.controller.dto;

import com.ramiaka.grooming.catalog.model.petsize.PetSize;

public record PetSizeResponse(Long id, String name, boolean active) {

    public static PetSizeResponse from(PetSize petSize) {
        return new PetSizeResponse(petSize.getId(), petSize.getName(), petSize.isActive());
    }
}

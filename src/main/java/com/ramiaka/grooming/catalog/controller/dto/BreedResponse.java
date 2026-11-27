package com.ramiaka.grooming.catalog.controller.dto;

import com.ramiaka.grooming.catalog.model.breed.Breed;

public record BreedResponse(Long id, String name, Long specieId, boolean active) {

    public static BreedResponse from(Breed breed) {
        return new BreedResponse(
                breed.getId(), breed.getName(), breed.getSpecies().getId(), breed.isActive());
    }
}

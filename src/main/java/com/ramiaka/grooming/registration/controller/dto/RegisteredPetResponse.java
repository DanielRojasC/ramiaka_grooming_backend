package com.ramiaka.grooming.registration.controller.dto;

import com.ramiaka.grooming.pet.PetSnapshot;
import org.jspecify.annotations.Nullable;

public record RegisteredPetResponse(
        Long id,
        String name,
        Long specieId,
        @Nullable Long breedId,
        boolean active,
        @Nullable String profilePhotoUrl) {

    public static RegisteredPetResponse from(PetSnapshot pet) {
        return new RegisteredPetResponse(
                pet.id(), pet.name(), pet.specieId(), pet.breedId(), pet.active(), pet.profilePhotoUrl());
    }
}

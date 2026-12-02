package com.ramiaka.grooming.pet;

import org.jspecify.annotations.Nullable;

public record PetSnapshot(
        Long id,
        Long clientId,
        String name,
        Long specieId,
        @Nullable Long breedId,
        boolean active,
        @Nullable String profilePhotoUrl) {}

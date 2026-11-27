package com.ramiaka.grooming.pet.controller.dto;

import com.ramiaka.grooming.client.ClientContact;
import com.ramiaka.grooming.pet.model.pet.Pet;
import org.jspecify.annotations.Nullable;

/** Full editable view of a pet; {@code version} is the opaque concurrency token (API contract §6). */
public record PetDetailResponse(
        Long id,
        Long clientId,
        String clientName,
        String name,
        Long specieId,
        @Nullable Long breedId,
        @Nullable Long sexId,
        @Nullable Long sizeId,
        @Nullable Long coatTypeId,
        @Nullable String color,
        @Nullable String notes,
        boolean vaccinationComplete,
        boolean dewormingComplete,
        boolean hasBittenBefore,
        boolean requiresMuzzle,
        @Nullable Boolean sterilized,
        boolean active,
        String version) {

    public static PetDetailResponse from(Pet pet, ClientContact owner) {
        return new PetDetailResponse(
                pet.getId(),
                pet.getClientId(),
                owner.fullName(),
                pet.getName(),
                pet.getSpecieId(),
                pet.getBreedId(),
                pet.getSexId(),
                pet.getSizeId(),
                pet.getCoatTypeId(),
                pet.getColor(),
                pet.getNotes(),
                pet.isVaccinationComplete(),
                pet.isDewormingComplete(),
                pet.isHasBittenBefore(),
                pet.isRequiresMuzzle(),
                pet.getSterilized(),
                pet.isActive(),
                pet.versionToken());
    }
}

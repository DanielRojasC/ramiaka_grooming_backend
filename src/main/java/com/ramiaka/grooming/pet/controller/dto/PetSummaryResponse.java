package com.ramiaka.grooming.pet.controller.dto;

import com.ramiaka.grooming.client.ClientContact;
import com.ramiaka.grooming.pet.model.pet.PetListing;
import org.jspecify.annotations.Nullable;

/**
 * Listing view of a pet, with the owner's name and phone and the precautions declared by the owner. The photo itself
 * is served by {@code GET /pets/{id}/profile-photo}; {@code profilePhotoVersion} is present only when there is one.
 */
public record PetSummaryResponse(
        Long id,
        String name,
        Long specieId,
        String specieName,
        @Nullable Long breedId,
        @Nullable String breedName,
        Long clientId,
        String clientName,
        String clientPhone,
        boolean hasBittenBefore,
        boolean requiresMuzzle,
        boolean active,
        @Nullable String profilePhotoVersion,
        String version) {

    public static PetSummaryResponse from(PetListing pet, ClientContact owner) {
        var breed = pet.getBreed();
        return new PetSummaryResponse(
                pet.getId(),
                pet.getName(),
                pet.getSpecieId(),
                pet.getSpecies().getName(),
                pet.getBreedId(),
                breed == null ? null : breed.getName(),
                pet.getClientId(),
                owner.fullName(),
                owner.primaryPhone(),
                pet.isHasBittenBefore(),
                pet.isRequiresMuzzle(),
                pet.isActive(),
                pet.getProfilePhotoVersion(),
                pet.versionToken());
    }
}

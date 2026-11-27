package com.ramiaka.grooming.pet.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** Full replacement of the editable pet fields; optional {@code null} values clear the stored one. */
public record UpdatePetRequest(
        @NotBlank @Size(max = 80) String name,
        @NotNull Long specieId,
        @Nullable Long breedId,
        @Nullable Long sexId,
        @Nullable Long sizeId,
        @Nullable Long coatTypeId,
        @Nullable @Size(max = 80) String color,
        @Nullable String notes,
        @NotNull Boolean vaccinationComplete,
        @NotNull Boolean dewormingComplete,
        @NotNull Boolean hasBittenBefore,
        @NotNull Boolean requiresMuzzle,
        @Nullable Boolean sterilized,
        @NotBlank String version) {}

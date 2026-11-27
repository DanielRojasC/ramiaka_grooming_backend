package com.ramiaka.grooming.registration.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

public record RegisterPetRequest(
        @NotBlank @Size(max = 80) String name,
        @NotNull Long specieId,
        @Nullable Long breedId,
        @Nullable Long sexId,
        @Nullable Long sizeId,
        @Nullable Long coatTypeId,
        @Nullable LocalDate birthDate,
        @Nullable BigDecimal ageValue,
        @Nullable Long ageUnitId,
        @Nullable BigDecimal weightKg,
        @Nullable @Size(max = 80) String color,
        boolean vaccinationComplete,
        boolean dewormingComplete,
        boolean hasBittenBefore,
        boolean requiresMuzzle,
        @Nullable Boolean sterilized,
        @Nullable String allergies,
        @Nullable String preexistingConditions,
        @Nullable String notes) {}

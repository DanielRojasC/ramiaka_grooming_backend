package com.ramiaka.grooming.pet;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

public record NewPetCommand(
        String name,
        Long specieId,
        @Nullable Long breedId,
        @Nullable Long sexId,
        @Nullable Long sizeId,
        @Nullable Long coatTypeId,
        @Nullable LocalDate birthDate,
        @Nullable BigDecimal ageValue,
        @Nullable Long ageUnitId,
        @Nullable BigDecimal weightKg,
        @Nullable String color,
        boolean vaccinationComplete,
        boolean dewormingComplete,
        boolean hasBittenBefore,
        boolean requiresMuzzle,
        @Nullable Boolean sterilized,
        @Nullable String allergies,
        @Nullable String preexistingConditions,
        @Nullable String notes) {}

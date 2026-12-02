package com.ramiaka.grooming.pet;

import com.ramiaka.grooming.pet.model.pet.enums.BathReaction;
import com.ramiaka.grooming.pet.model.pet.enums.DogSocialization;
import com.ramiaka.grooming.pet.model.pet.enums.DryerNoiseReaction;
import com.ramiaka.grooming.pet.model.pet.enums.ManipulationTolerance;
import com.ramiaka.grooming.pet.model.pet.enums.ToolsReaction;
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
        @Nullable String currentMedications,
        @Nullable ManipulationTolerance manipulationPaws,
        @Nullable ManipulationTolerance manipulationEars,
        @Nullable ManipulationTolerance manipulationMuzzle,
        @Nullable ManipulationTolerance manipulationTail,
        @Nullable ManipulationTolerance manipulationBelly,
        @Nullable ManipulationTolerance manipulationBack,
        @Nullable String manipulationNotes,
        @Nullable BathReaction bathReaction,
        @Nullable DryerNoiseReaction dryerNoiseReaction,
        @Nullable ToolsReaction toolsReaction,
        @Nullable String groomingBehaviorNotes,
        boolean growls,
        boolean showsTeeth,
        boolean bites,
        boolean airSnaps,
        boolean guardsBodyArea,
        boolean fearBasedDefense,
        @Nullable String aggressionNotes,
        boolean isPuppy,
        boolean isSenior,
        boolean isBrachycephalic,
        boolean hasEpilepsy,
        boolean hasHeartCondition,
        boolean dogAggressive,
        boolean separationAnxiety,
        @Nullable String specialConditionsNotes,
        @Nullable DogSocialization dogSocialization,
        @Nullable String socializationNotes,
        boolean allowPhotos,
        @Nullable String profilePhotoUrl,
        @Nullable String notes) {}

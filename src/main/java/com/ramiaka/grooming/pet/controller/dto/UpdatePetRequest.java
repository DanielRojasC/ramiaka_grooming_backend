package com.ramiaka.grooming.pet.controller.dto;

import com.ramiaka.grooming.pet.model.pet.enums.BathReaction;
import com.ramiaka.grooming.pet.model.pet.enums.DogSocialization;
import com.ramiaka.grooming.pet.model.pet.enums.DryerNoiseReaction;
import com.ramiaka.grooming.pet.model.pet.enums.ManipulationTolerance;
import com.ramiaka.grooming.pet.model.pet.enums.ToolsReaction;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

/** Full replacement of the editable pet fields; optional {@code null} values clear the stored one. */
public record UpdatePetRequest(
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
        @Nullable String notes,
        @NotNull Boolean vaccinationComplete,
        @NotNull Boolean dewormingComplete,
        @NotNull Boolean hasBittenBefore,
        @NotNull Boolean requiresMuzzle,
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

        @Schema(
                description =
                        "Data URL JPEG o PNG (base64 estándar), hasta 360000 caracteres y 256 KiB decodificados; la cabecera"
                                + " debe ser legible y declarar como máximo 4096 px por lado y 16 MP (ADR 0014 / 0024). null o"
                                + " blanco = sin foto")
        @Nullable
        @Size(max = 360000)
        String profilePhotoUrl,

        @NotBlank String version) {

    @AssertTrue(message = "ageValue y ageUnitId deben ir ambos o ninguno")
    public boolean isAgePairValid() {
        return (ageValue == null) == (ageUnitId == null);
    }
}

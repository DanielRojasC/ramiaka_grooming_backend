package com.ramiaka.grooming.admission.controller.dto;

import com.ramiaka.grooming.admission.model.admission.enums.GeneralState;
import com.ramiaka.grooming.admission.model.admission.enums.SessionRiskLevel;
import com.ramiaka.grooming.admission.model.admission.enums.TableHandling;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import org.jspecify.annotations.Nullable;

public record UpdateAssessmentRequest(
        @NotNull Long triageDecisionId,
        @Nullable @Size(max = 4000) String triageRestrictionsNotes,
        @Nullable @Size(max = 4000) String behaviorNotes,
        @NotNull GeneralState generalState,
        boolean requiresMuzzleToday,
        boolean aggressiveRisk,
        @Nullable @Min(0) @Max(5) Short fasLevel,
        @Nullable TableHandling tableHandling,
        boolean stressToday,
        @Nullable @Size(max = 4000) String stressNotes,
        boolean coatIssueToday,
        @Nullable @Size(max = 4000) String coatNotes,
        boolean painToday,
        @Nullable @Size(max = 4000) String painNotes,
        @Nullable SessionRiskLevel sessionRiskLevel,
        @Nullable @Size(max = 4000) String handlingNotes,
        @Nullable @Min(0) @Max(400) Short heartRateBpm,
        @Nullable @Min(0) @Max(200) Short respiratoryRateRpm,
        @Nullable @Size(max = 50) String mucousColor,
        @Nullable @DecimalMin("20.0") @DecimalMax("45.0") BigDecimal temperatureC,
        boolean eyesFinding,
        @Nullable @Size(max = 4000) String eyesNotes,
        boolean earsFinding,
        @Nullable @Size(max = 4000) String earsNotes,
        boolean mouthFinding,
        @Nullable @Size(max = 4000) String mouthNotes,
        boolean nailsPadsFinding,
        @Nullable @Size(max = 4000) String nailsPadsNotes,
        boolean skinCoatFinding,
        @Nullable @Size(max = 4000) String skinCoatNotes,
        boolean hasFleas,
        boolean hasTicks,
        boolean parasitesNone,
        @Nullable @Size(max = 4000) String specificFindings,
        @Nullable @Size(max = 4000) String findingsBodyLocation,
        @Nullable Boolean vaccinationUpToDate,
        @Nullable Boolean dewormingUpToDate,
        @NotBlank String version) {}

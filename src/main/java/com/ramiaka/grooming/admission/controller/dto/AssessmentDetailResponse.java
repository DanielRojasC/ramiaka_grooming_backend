package com.ramiaka.grooming.admission.controller.dto;

import com.ramiaka.grooming.admission.model.admission.Admission;
import com.ramiaka.grooming.admission.model.admission.enums.AdmissionAction;
import com.ramiaka.grooming.admission.model.admission.enums.GeneralState;
import com.ramiaka.grooming.admission.model.admission.enums.SessionRiskLevel;
import com.ramiaka.grooming.admission.model.admission.enums.TableHandling;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record AssessmentDetailResponse(
        Long admissionId,
        Long triageDecisionId,
        String triageDecisionName,
        @Nullable String triageRestrictionsNotes,
        Instant triageDecidedAt,
        @Nullable String behaviorNotes,
        GeneralState generalState,
        boolean requiresMuzzleToday,
        boolean aggressiveRisk,
        @Nullable Short fasLevel,
        @Nullable TableHandling tableHandling,
        boolean stressToday,
        @Nullable String stressNotes,
        boolean coatIssueToday,
        @Nullable String coatNotes,
        boolean painToday,
        @Nullable String painNotes,
        @Nullable SessionRiskLevel sessionRiskLevel,
        @Nullable String handlingNotes,
        @Nullable Short heartRateBpm,
        @Nullable Short respiratoryRateRpm,
        @Nullable String mucousColor,
        @Nullable BigDecimal temperatureC,
        boolean eyesFinding,
        @Nullable String eyesNotes,
        boolean earsFinding,
        @Nullable String earsNotes,
        boolean mouthFinding,
        @Nullable String mouthNotes,
        boolean nailsPadsFinding,
        @Nullable String nailsPadsNotes,
        boolean skinCoatFinding,
        @Nullable String skinCoatNotes,
        boolean hasFleas,
        boolean hasTicks,
        boolean parasitesNone,
        @Nullable String specificFindings,
        @Nullable String findingsBodyLocation,
        @Nullable Boolean vaccinationUpToDate,
        @Nullable Boolean dewormingUpToDate,
        String version,
        List<AdmissionAction> allowedActions) {

    public static AssessmentDetailResponse from(Admission admission) {
        var triage = admission.requireTriageDecision();
        return new AssessmentDetailResponse(
                admission.getId(),
                triage.getId(),
                triage.getName(),
                admission.getTriageRestrictionsNotes(),
                admission.getTriageDecidedAt(),
                admission.getBehaviorNotes(),
                admission.getGeneralState(),
                admission.isRequiresMuzzleToday(),
                admission.isAggressiveRisk(),
                admission.getFasLevel(),
                admission.getTableHandling(),
                admission.isStressToday(),
                admission.getStressNotes(),
                admission.isCoatIssueToday(),
                admission.getCoatNotes(),
                admission.isPainToday(),
                admission.getPainNotes(),
                admission.getSessionRiskLevel(),
                admission.getHandlingNotes(),
                admission.getHeartRateBpm(),
                admission.getRespiratoryRateRpm(),
                admission.getMucousColor(),
                admission.getTemperatureC(),
                admission.isEyesFinding(),
                admission.getEyesNotes(),
                admission.isEarsFinding(),
                admission.getEarsNotes(),
                admission.isMouthFinding(),
                admission.getMouthNotes(),
                admission.isNailsPadsFinding(),
                admission.getNailsPadsNotes(),
                admission.isSkinCoatFinding(),
                admission.getSkinCoatNotes(),
                admission.isHasFleas(),
                admission.isHasTicks(),
                admission.isParasitesNone(),
                admission.getSpecificFindings(),
                admission.getFindingsBodyLocation(),
                admission.getVaccinationUpToDate(),
                admission.getDewormingUpToDate(),
                admission.versionToken(),
                admission.allowedActions().stream()
                        .filter(action -> action == AdmissionAction.UPDATE)
                        .toList());
    }
}

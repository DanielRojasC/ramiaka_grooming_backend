package com.ramiaka.grooming.admission.model.admission;

import com.ramiaka.grooming.admission.exception.enums.AdmissionError;
import com.ramiaka.grooming.admission.model.admission.enums.AcceptanceRelationship;
import com.ramiaka.grooming.admission.model.admission.enums.AdmissionAction;
import com.ramiaka.grooming.admission.model.admission.enums.AdmissionStatus;
import com.ramiaka.grooming.admission.model.admission.enums.GeneralState;
import com.ramiaka.grooming.admission.model.admission.enums.SessionRiskLevel;
import com.ramiaka.grooming.admission.model.admission.enums.TableHandling;
import com.ramiaka.grooming.catalog.model.status.Status;
import com.ramiaka.grooming.catalog.model.triagedecision.TriageDecision;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
import com.ramiaka.grooming.shared.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

@Entity
@Table(schema = "business", name = "intake")
public class Admission extends BaseEntity {

    @Column(name = "client_id", nullable = false, updatable = false)
    private Long clientId;

    @Column(name = "pet_id", nullable = false, updatable = false)
    private Long petId;

    @Column(name = "appointment_id")
    private @Nullable Long appointmentId;

    @Column(name = "stylist_user_id")
    private @Nullable Long stylistUserId;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "estimated_exit_at")
    private @Nullable Instant estimatedExitAt;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "status_id", nullable = false)
    private @Nullable Status status;

    @Enumerated(EnumType.STRING)
    @Column(name = "general_state", nullable = false, length = 20)
    private GeneralState generalState;

    @Column(name = "behavior_notes", columnDefinition = "text")
    private @Nullable String behaviorNotes;

    @Column(name = "requires_muzzle_today", nullable = false)
    private boolean requiresMuzzleToday;

    @Column(name = "aggressive_risk", nullable = false)
    private boolean aggressiveRisk;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "triage_decision_id", nullable = false)
    private @Nullable TriageDecision triageDecision;

    @Column(name = "triage_restrictions_notes", columnDefinition = "text")
    private @Nullable String triageRestrictionsNotes;

    @Column(name = "triage_decided_at", nullable = false)
    private Instant triageDecidedAt;

    @Column(name = "heart_rate_bpm")
    private @Nullable Short heartRateBpm;

    @Column(name = "respiratory_rate_rpm")
    private @Nullable Short respiratoryRateRpm;

    @Column(name = "mucous_color", length = 50)
    private @Nullable String mucousColor;

    @Column(name = "temperature_c", precision = 4, scale = 1)
    private @Nullable BigDecimal temperatureC;

    @Column(name = "eyes_finding", nullable = false)
    private boolean eyesFinding;

    @Column(name = "eyes_notes", columnDefinition = "text")
    private @Nullable String eyesNotes;

    @Column(name = "ears_finding", nullable = false)
    private boolean earsFinding;

    @Column(name = "ears_notes", columnDefinition = "text")
    private @Nullable String earsNotes;

    @Column(name = "mouth_finding", nullable = false)
    private boolean mouthFinding;

    @Column(name = "mouth_notes", columnDefinition = "text")
    private @Nullable String mouthNotes;

    @Column(name = "nails_pads_finding", nullable = false)
    private boolean nailsPadsFinding;

    @Column(name = "nails_pads_notes", columnDefinition = "text")
    private @Nullable String nailsPadsNotes;

    @Column(name = "skin_coat_finding", nullable = false)
    private boolean skinCoatFinding;

    @Column(name = "skin_coat_notes", columnDefinition = "text")
    private @Nullable String skinCoatNotes;

    @Column(name = "has_fleas", nullable = false)
    private boolean hasFleas;

    @Column(name = "has_ticks", nullable = false)
    private boolean hasTicks;

    @Column(name = "parasites_none", nullable = false)
    private boolean parasitesNone;

    @Column(name = "specific_findings", columnDefinition = "text")
    private @Nullable String specificFindings;

    @Column(name = "findings_body_location", columnDefinition = "text")
    private @Nullable String findingsBodyLocation;

    @Column(name = "vaccination_up_to_date")
    private @Nullable Boolean vaccinationUpToDate;

    @Column(name = "deworming_up_to_date")
    private @Nullable Boolean dewormingUpToDate;

    @Column(name = "style_instructions", columnDefinition = "text")
    private @Nullable String styleInstructions;

    @Column(name = "auth_severe_mats_shave", nullable = false)
    private boolean authSevereMatsShave;

    @Column(name = "auth_parasite_protocol", nullable = false)
    private boolean authParasiteProtocol;

    @Column(name = "auth_vet_emergency", nullable = false)
    private boolean authVetEmergency;

    @Column(name = "auth_suspend_if_aggressive", nullable = false)
    private boolean authSuspendIfAggressive;

    @Column(name = "owner_signature_url", columnDefinition = "text")
    private @Nullable String ownerSignatureUrl;

    @Column(name = "stylist_signature_url", columnDefinition = "text")
    private @Nullable String stylistSignatureUrl;

    @Column(name = "accepted_at")
    private @Nullable Instant acceptedAt;

    @Column(columnDefinition = "text")
    private @Nullable String notes;

    @Column(name = "fas_level")
    private @Nullable Short fasLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "table_handling", length = 30)
    private @Nullable TableHandling tableHandling;

    @Column(name = "stress_today", nullable = false)
    private boolean stressToday;

    @Column(name = "stress_notes", columnDefinition = "text")
    private @Nullable String stressNotes;

    @Column(name = "coat_issue_today", nullable = false)
    private boolean coatIssueToday;

    @Column(name = "coat_notes", columnDefinition = "text")
    private @Nullable String coatNotes;

    @Column(name = "pain_today", nullable = false)
    private boolean painToday;

    @Column(name = "pain_notes", columnDefinition = "text")
    private @Nullable String painNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_risk_level", length = 10)
    private @Nullable SessionRiskLevel sessionRiskLevel;

    @Column(name = "handling_notes", columnDefinition = "text")
    private @Nullable String handlingNotes;

    protected Admission() {
        this.clientId = 0L;
        this.petId = 0L;
        this.receivedAt = Instant.EPOCH;
        this.generalState = GeneralState.TRANQUILO;
        this.triageDecidedAt = Instant.EPOCH;
    }

    public static Admission draft(
            long clientId,
            long petId,
            @Nullable Long appointmentId,
            @Nullable Long stylistUserId,
            Instant receivedAt,
            Status draftStatus,
            TriageDecision triageDecision,
            Instant triageDecidedAt) {
        var admission = new Admission();
        admission.clientId = clientId;
        admission.petId = petId;
        admission.appointmentId = appointmentId;
        admission.stylistUserId = stylistUserId;
        admission.receivedAt = receivedAt;
        admission.status = draftStatus;
        admission.generalState = GeneralState.TRANQUILO;
        admission.triageDecision = triageDecision;
        admission.triageDecidedAt = triageDecidedAt;
        return admission;
    }

    public AdmissionStatus apiStatus() {
        return AdmissionStatus.fromDbName(requireStatus().getName());
    }

    public Set<AdmissionAction> allowedActions() {
        return switch (apiStatus()) {
            case DRAFT -> EnumSet.of(AdmissionAction.UPDATE, AdmissionAction.REGISTER, AdmissionAction.VOID);
            case REGISTERED -> EnumSet.of(AdmissionAction.ACCEPT, AdmissionAction.VOID);
            case ACCEPTED, VOIDED -> EnumSet.noneOf(AdmissionAction.class);
        };
    }

    /**
     * Soft-void (ADR 0012). Already {@code VOIDED} is a no-op ({@code false}).
     * {@code ACCEPTED} is blocked with a contextual {@code INVALID_STATUS_TRANSITION} detail.
     *
     * @return {@code true} if the status changed to voided
     */
    public boolean voidAdmission(Status voidedStatus) {
        var current = apiStatus();
        if (current == AdmissionStatus.VOIDED) {
            return false;
        }
        if (current == AdmissionStatus.ACCEPTED) {
            throw BusinessRuleException.withDetail(
                    AdmissionError.INVALID_STATUS_TRANSITION,
                    "No se puede anular un ingreso ya aceptado. Si la atención o el egreso están en"
                            + " curso, ciérralos por su flujo o usa una corrección de ingreso.");
        }
        if (current != AdmissionStatus.DRAFT && current != AdmissionStatus.REGISTERED) {
            throw new BusinessRuleException(AdmissionError.INVALID_STATUS_TRANSITION);
        }
        this.status = voidedStatus;
        return true;
    }

    public void requireDraft() {
        if (apiStatus() != AdmissionStatus.DRAFT) {
            throw new BusinessRuleException(AdmissionError.INVALID_STATUS_TRANSITION);
        }
    }

    public void requireRegistered() {
        if (apiStatus() != AdmissionStatus.REGISTERED) {
            throw new BusinessRuleException(AdmissionError.INVALID_STATUS_TRANSITION);
        }
    }

    public void validateParasitesConsistency() {
        if (parasitesNone && (hasFleas || hasTicks)) {
            throw new InvalidRequestException(
                    "parasitesNone", "INCONSISTENT", "Si no hay parásitos, pulgas y garrapatas deben ser false.");
        }
    }

    public void validateFasLevel(@Nullable Integer level) {
        if (level != null && (level < 0 || level > 5)) {
            throw new InvalidRequestException("fasLevel", "OUT_OF_RANGE", "El nivel FAS debe estar entre 0 y 5.");
        }
    }

    /**
     * Full draft update. Returns names of fields that changed.
     */
    public List<String> updateDraft(
            @Nullable Long appointmentId,
            Instant receivedAt,
            @Nullable Instant estimatedExitAt,
            GeneralState generalState,
            @Nullable String behaviorNotes,
            boolean requiresMuzzleToday,
            boolean aggressiveRisk,
            TriageDecision triageDecision,
            Instant now,
            @Nullable String triageRestrictionsNotes,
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
            @Nullable String styleInstructions,
            boolean authSevereMatsShave,
            boolean authParasiteProtocol,
            boolean authVetEmergency,
            boolean authSuspendIfAggressive,
            @Nullable String notes,
            @Nullable Short fasLevel,
            @Nullable TableHandling tableHandling,
            boolean stressToday,
            @Nullable String stressNotes,
            boolean coatIssueToday,
            @Nullable String coatNotes,
            boolean painToday,
            @Nullable String painNotes,
            @Nullable SessionRiskLevel sessionRiskLevel,
            @Nullable String handlingNotes) {
        requireDraft();
        if (parasitesNone && (hasFleas || hasTicks)) {
            throw new InvalidRequestException(
                    "parasitesNone", "INCONSISTENT", "Si no hay parásitos, pulgas y garrapatas deben ser false.");
        }
        if (fasLevel != null && (fasLevel < 0 || fasLevel > 5)) {
            throw new InvalidRequestException("fasLevel", "OUT_OF_RANGE", "El nivel FAS debe estar entre 0 y 5.");
        }

        var changed = new LinkedHashSet<String>();
        if (!Objects.equals(this.appointmentId, appointmentId)) {
            this.appointmentId = appointmentId;
            changed.add("appointmentId");
        }
        if (!this.receivedAt.equals(receivedAt)) {
            this.receivedAt = receivedAt;
            changed.add("receivedAt");
        }
        if (!Objects.equals(this.estimatedExitAt, estimatedExitAt)) {
            this.estimatedExitAt = estimatedExitAt;
            changed.add("estimatedExitAt");
        }
        if (this.generalState != generalState) {
            this.generalState = generalState;
            changed.add("generalState");
        }
        if (!Objects.equals(this.behaviorNotes, behaviorNotes)) {
            this.behaviorNotes = behaviorNotes;
            changed.add("behaviorNotes");
        }
        if (this.requiresMuzzleToday != requiresMuzzleToday) {
            this.requiresMuzzleToday = requiresMuzzleToday;
            changed.add("requiresMuzzleToday");
        }
        if (this.aggressiveRisk != aggressiveRisk) {
            this.aggressiveRisk = aggressiveRisk;
            changed.add("aggressiveRisk");
        }
        var currentTriageId = requireTriageDecision().getId();
        if (!currentTriageId.equals(triageDecision.getId())) {
            this.triageDecision = triageDecision;
            this.triageDecidedAt = now;
            changed.add("triageDecisionId");
            changed.add("triageDecidedAt");
        }
        if (!Objects.equals(this.triageRestrictionsNotes, triageRestrictionsNotes)) {
            this.triageRestrictionsNotes = triageRestrictionsNotes;
            changed.add("triageRestrictionsNotes");
        }
        if (!Objects.equals(this.heartRateBpm, heartRateBpm)) {
            this.heartRateBpm = heartRateBpm;
            changed.add("heartRateBpm");
        }
        if (!Objects.equals(this.respiratoryRateRpm, respiratoryRateRpm)) {
            this.respiratoryRateRpm = respiratoryRateRpm;
            changed.add("respiratoryRateRpm");
        }
        if (!Objects.equals(this.mucousColor, mucousColor)) {
            this.mucousColor = mucousColor;
            changed.add("mucousColor");
        }
        if (!Objects.equals(this.temperatureC, temperatureC)) {
            this.temperatureC = temperatureC;
            changed.add("temperatureC");
        }
        if (this.eyesFinding != eyesFinding) {
            this.eyesFinding = eyesFinding;
            changed.add("eyesFinding");
        }
        if (!Objects.equals(this.eyesNotes, eyesNotes)) {
            this.eyesNotes = eyesNotes;
            changed.add("eyesNotes");
        }
        if (this.earsFinding != earsFinding) {
            this.earsFinding = earsFinding;
            changed.add("earsFinding");
        }
        if (!Objects.equals(this.earsNotes, earsNotes)) {
            this.earsNotes = earsNotes;
            changed.add("earsNotes");
        }
        if (this.mouthFinding != mouthFinding) {
            this.mouthFinding = mouthFinding;
            changed.add("mouthFinding");
        }
        if (!Objects.equals(this.mouthNotes, mouthNotes)) {
            this.mouthNotes = mouthNotes;
            changed.add("mouthNotes");
        }
        if (this.nailsPadsFinding != nailsPadsFinding) {
            this.nailsPadsFinding = nailsPadsFinding;
            changed.add("nailsPadsFinding");
        }
        if (!Objects.equals(this.nailsPadsNotes, nailsPadsNotes)) {
            this.nailsPadsNotes = nailsPadsNotes;
            changed.add("nailsPadsNotes");
        }
        if (this.skinCoatFinding != skinCoatFinding) {
            this.skinCoatFinding = skinCoatFinding;
            changed.add("skinCoatFinding");
        }
        if (!Objects.equals(this.skinCoatNotes, skinCoatNotes)) {
            this.skinCoatNotes = skinCoatNotes;
            changed.add("skinCoatNotes");
        }
        if (this.hasFleas != hasFleas) {
            this.hasFleas = hasFleas;
            changed.add("hasFleas");
        }
        if (this.hasTicks != hasTicks) {
            this.hasTicks = hasTicks;
            changed.add("hasTicks");
        }
        if (this.parasitesNone != parasitesNone) {
            this.parasitesNone = parasitesNone;
            changed.add("parasitesNone");
        }
        if (!Objects.equals(this.specificFindings, specificFindings)) {
            this.specificFindings = specificFindings;
            changed.add("specificFindings");
        }
        if (!Objects.equals(this.findingsBodyLocation, findingsBodyLocation)) {
            this.findingsBodyLocation = findingsBodyLocation;
            changed.add("findingsBodyLocation");
        }
        if (!Objects.equals(this.vaccinationUpToDate, vaccinationUpToDate)) {
            this.vaccinationUpToDate = vaccinationUpToDate;
            changed.add("vaccinationUpToDate");
        }
        if (!Objects.equals(this.dewormingUpToDate, dewormingUpToDate)) {
            this.dewormingUpToDate = dewormingUpToDate;
            changed.add("dewormingUpToDate");
        }
        if (!Objects.equals(this.styleInstructions, styleInstructions)) {
            this.styleInstructions = styleInstructions;
            changed.add("styleInstructions");
        }
        if (this.authSevereMatsShave != authSevereMatsShave) {
            this.authSevereMatsShave = authSevereMatsShave;
            changed.add("authSevereMatsShave");
        }
        if (this.authParasiteProtocol != authParasiteProtocol) {
            this.authParasiteProtocol = authParasiteProtocol;
            changed.add("authParasiteProtocol");
        }
        if (this.authVetEmergency != authVetEmergency) {
            this.authVetEmergency = authVetEmergency;
            changed.add("authVetEmergency");
        }
        if (this.authSuspendIfAggressive != authSuspendIfAggressive) {
            this.authSuspendIfAggressive = authSuspendIfAggressive;
            changed.add("authSuspendIfAggressive");
        }
        if (!Objects.equals(this.notes, notes)) {
            this.notes = notes;
            changed.add("notes");
        }
        if (!Objects.equals(this.fasLevel, fasLevel)) {
            this.fasLevel = fasLevel;
            changed.add("fasLevel");
        }
        if (this.tableHandling != tableHandling) {
            this.tableHandling = tableHandling;
            changed.add("tableHandling");
        }
        if (this.stressToday != stressToday) {
            this.stressToday = stressToday;
            changed.add("stressToday");
        }
        if (!Objects.equals(this.stressNotes, stressNotes)) {
            this.stressNotes = stressNotes;
            changed.add("stressNotes");
        }
        if (this.coatIssueToday != coatIssueToday) {
            this.coatIssueToday = coatIssueToday;
            changed.add("coatIssueToday");
        }
        if (!Objects.equals(this.coatNotes, coatNotes)) {
            this.coatNotes = coatNotes;
            changed.add("coatNotes");
        }
        if (this.painToday != painToday) {
            this.painToday = painToday;
            changed.add("painToday");
        }
        if (!Objects.equals(this.painNotes, painNotes)) {
            this.painNotes = painNotes;
            changed.add("painNotes");
        }
        if (this.sessionRiskLevel != sessionRiskLevel) {
            this.sessionRiskLevel = sessionRiskLevel;
            changed.add("sessionRiskLevel");
        }
        if (!Objects.equals(this.handlingNotes, handlingNotes)) {
            this.handlingNotes = handlingNotes;
            changed.add("handlingNotes");
        }
        return new ArrayList<>(changed);
    }

    public List<String> updateAssessmentSubset(
            TriageDecision triageDecision,
            Instant now,
            @Nullable String triageRestrictionsNotes,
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
            @Nullable Boolean dewormingUpToDate) {
        return updateDraft(
                this.appointmentId,
                this.receivedAt,
                this.estimatedExitAt,
                generalState,
                behaviorNotes,
                requiresMuzzleToday,
                aggressiveRisk,
                triageDecision,
                now,
                triageRestrictionsNotes,
                heartRateBpm,
                respiratoryRateRpm,
                mucousColor,
                temperatureC,
                eyesFinding,
                eyesNotes,
                earsFinding,
                earsNotes,
                mouthFinding,
                mouthNotes,
                nailsPadsFinding,
                nailsPadsNotes,
                skinCoatFinding,
                skinCoatNotes,
                hasFleas,
                hasTicks,
                parasitesNone,
                specificFindings,
                findingsBodyLocation,
                vaccinationUpToDate,
                dewormingUpToDate,
                this.styleInstructions,
                this.authSevereMatsShave,
                this.authParasiteProtocol,
                this.authVetEmergency,
                this.authSuspendIfAggressive,
                this.notes,
                fasLevel,
                tableHandling,
                stressToday,
                stressNotes,
                coatIssueToday,
                coatNotes,
                painToday,
                painNotes,
                sessionRiskLevel,
                handlingNotes);
    }

    public void register(Status registeredStatus, @Nullable Long stylistUserId) {
        requireDraft();
        validateParasitesConsistency();
        if (receivedAt == null) {
            throw new InvalidRequestException("receivedAt", "REQUIRED", "La fecha de recepción es obligatoria.");
        }
        if (generalState == null) {
            throw new InvalidRequestException("generalState", "REQUIRED", "El estado general es obligatorio.");
        }
        requireTriageDecision();
        this.status = registeredStatus;
        if (stylistUserId != null) {
            this.stylistUserId = stylistUserId;
        }
    }

    /**
     * Applies operational authorizations while REGISTERED, before accept.
     * Not available via PUT (updateDraft still requires DRAFT).
     */
    public void applyOperationalAuthorizations(
            boolean authSevereMatsShave,
            boolean authParasiteProtocol,
            boolean authVetEmergency,
            boolean authSuspendIfAggressive) {
        requireRegistered();
        this.authSevereMatsShave = authSevereMatsShave;
        this.authParasiteProtocol = authParasiteProtocol;
        this.authVetEmergency = authVetEmergency;
        this.authSuspendIfAggressive = authSuspendIfAggressive;
    }

    public void accept(
            Status acceptedStatus, Instant acceptedAt, String acceptedByName, AcceptanceRelationship relationship) {
        requireRegistered();
        this.status = acceptedStatus;
        this.acceptedAt = acceptedAt;
        this.ownerSignatureUrl = AcceptanceEvidence.encode(acceptedByName, relationship);
    }

    public Long getClientId() {
        return clientId;
    }

    public Long getPetId() {
        return petId;
    }

    public @Nullable Long getAppointmentId() {
        return appointmentId;
    }

    public @Nullable Long getStylistUserId() {
        return stylistUserId;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public @Nullable Instant getEstimatedExitAt() {
        return estimatedExitAt;
    }

    public Status requireStatus() {
        return Objects.requireNonNull(status, "status");
    }

    public GeneralState getGeneralState() {
        return generalState;
    }

    public @Nullable String getBehaviorNotes() {
        return behaviorNotes;
    }

    public boolean isRequiresMuzzleToday() {
        return requiresMuzzleToday;
    }

    public boolean isAggressiveRisk() {
        return aggressiveRisk;
    }

    public TriageDecision requireTriageDecision() {
        return Objects.requireNonNull(triageDecision, "triageDecision");
    }

    public @Nullable String getTriageRestrictionsNotes() {
        return triageRestrictionsNotes;
    }

    public Instant getTriageDecidedAt() {
        return triageDecidedAt;
    }

    public @Nullable Short getHeartRateBpm() {
        return heartRateBpm;
    }

    public @Nullable Short getRespiratoryRateRpm() {
        return respiratoryRateRpm;
    }

    public @Nullable String getMucousColor() {
        return mucousColor;
    }

    public @Nullable BigDecimal getTemperatureC() {
        return temperatureC;
    }

    public boolean isEyesFinding() {
        return eyesFinding;
    }

    public @Nullable String getEyesNotes() {
        return eyesNotes;
    }

    public boolean isEarsFinding() {
        return earsFinding;
    }

    public @Nullable String getEarsNotes() {
        return earsNotes;
    }

    public boolean isMouthFinding() {
        return mouthFinding;
    }

    public @Nullable String getMouthNotes() {
        return mouthNotes;
    }

    public boolean isNailsPadsFinding() {
        return nailsPadsFinding;
    }

    public @Nullable String getNailsPadsNotes() {
        return nailsPadsNotes;
    }

    public boolean isSkinCoatFinding() {
        return skinCoatFinding;
    }

    public @Nullable String getSkinCoatNotes() {
        return skinCoatNotes;
    }

    public boolean isHasFleas() {
        return hasFleas;
    }

    public boolean isHasTicks() {
        return hasTicks;
    }

    public boolean isParasitesNone() {
        return parasitesNone;
    }

    public @Nullable String getSpecificFindings() {
        return specificFindings;
    }

    public @Nullable String getFindingsBodyLocation() {
        return findingsBodyLocation;
    }

    public @Nullable Boolean getVaccinationUpToDate() {
        return vaccinationUpToDate;
    }

    public @Nullable Boolean getDewormingUpToDate() {
        return dewormingUpToDate;
    }

    public @Nullable String getStyleInstructions() {
        return styleInstructions;
    }

    public boolean isAuthSevereMatsShave() {
        return authSevereMatsShave;
    }

    public boolean isAuthParasiteProtocol() {
        return authParasiteProtocol;
    }

    public boolean isAuthVetEmergency() {
        return authVetEmergency;
    }

    public boolean isAuthSuspendIfAggressive() {
        return authSuspendIfAggressive;
    }

    public @Nullable String getOwnerSignatureUrl() {
        return ownerSignatureUrl;
    }

    public @Nullable Instant getAcceptedAt() {
        return acceptedAt;
    }

    public @Nullable String getNotes() {
        return notes;
    }

    public @Nullable Short getFasLevel() {
        return fasLevel;
    }

    public @Nullable TableHandling getTableHandling() {
        return tableHandling;
    }

    public boolean isStressToday() {
        return stressToday;
    }

    public @Nullable String getStressNotes() {
        return stressNotes;
    }

    public boolean isCoatIssueToday() {
        return coatIssueToday;
    }

    public @Nullable String getCoatNotes() {
        return coatNotes;
    }

    public boolean isPainToday() {
        return painToday;
    }

    public @Nullable String getPainNotes() {
        return painNotes;
    }

    public @Nullable SessionRiskLevel getSessionRiskLevel() {
        return sessionRiskLevel;
    }

    public @Nullable String getHandlingNotes() {
        return handlingNotes;
    }
}

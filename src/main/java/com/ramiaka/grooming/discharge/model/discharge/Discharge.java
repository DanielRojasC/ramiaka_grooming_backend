package com.ramiaka.grooming.discharge.model.discharge;

import com.ramiaka.grooming.catalog.model.carerecommendation.CareRecommendation;
import com.ramiaka.grooming.catalog.model.status.Status;
import com.ramiaka.grooming.discharge.exception.enums.DischargeError;
import com.ramiaka.grooming.discharge.model.discharge.enums.DischargeAction;
import com.ramiaka.grooming.discharge.model.discharge.enums.DischargeStatus;
import com.ramiaka.grooming.discharge.model.discharge.enums.SessionBehavior;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

@Entity
@Table(schema = "business", name = "discharge")
public class Discharge extends BaseEntity {

    public static final String PLACEHOLDER_RECEIVER = "PENDIENTE";

    @Column(name = "attention_id", nullable = false, unique = true, updatable = false)
    private Long groomingSessionId;

    @Column(name = "appointment_id", nullable = false, updatable = false)
    private Long appointmentId;

    @Column(name = "pet_id", nullable = false, updatable = false)
    private Long petId;

    @Column(name = "stylist_user_id")
    private @Nullable Long stylistUserId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "status_id", nullable = false)
    private @Nullable Status status;

    @Column(name = "delivered_at", nullable = false)
    private Instant deliveredAt;

    @Column(name = "received_by_name", nullable = false, length = 120)
    private String receivedByName;

    @Column(name = "received_by_document", length = 30)
    private @Nullable String receivedByDocument;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_behavior", nullable = false, length = 30)
    private SessionBehavior sessionBehavior;

    @Column(name = "behavior_notes", columnDefinition = "text")
    private @Nullable String behaviorNotes;

    @Column(name = "sensitive_drying", nullable = false)
    private boolean sensitiveDrying;

    @Column(name = "sensitive_nail_trim", nullable = false)
    private boolean sensitiveNailTrim;

    @Column(name = "sensitive_paws", nullable = false)
    private boolean sensitivePaws;

    @Column(name = "sensitive_face_ears", nullable = false)
    private boolean sensitiveFaceEars;

    @Column(name = "findings_during_service", columnDefinition = "text")
    private @Nullable String findingsDuringService;

    @Column(name = "brushing_frequency", length = 120)
    private @Nullable String brushingFrequency;

    @Column(name = "next_appointment_suggested")
    private @Nullable LocalDate nextAppointmentSuggested;

    @Column(name = "vet_suggestion", nullable = false)
    private boolean vetSuggestion;

    @Column(name = "vet_suggestion_reason", columnDefinition = "text")
    private @Nullable String vetSuggestionReason;

    @Column(name = "other_observations", columnDefinition = "text")
    private @Nullable String otherObservations;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "care_recommendation_id")
    private @Nullable CareRecommendation careRecommendation;

    @Column(name = "final_style_notes", columnDefinition = "text")
    private @Nullable String finalStyleNotes;

    @Column(name = "owner_accepted", nullable = false)
    private boolean ownerAccepted;

    @Column(name = "owner_signature_url", columnDefinition = "text")
    private @Nullable String ownerSignatureUrl;

    @Column(name = "stylist_signature_url", columnDefinition = "text")
    private @Nullable String stylistSignatureUrl;

    @Column(name = "accepted_at")
    private @Nullable Instant acceptedAt;

    @Column(columnDefinition = "text")
    private @Nullable String notes;

    protected Discharge() {
        this.groomingSessionId = 0L;
        this.appointmentId = 0L;
        this.petId = 0L;
        this.deliveredAt = Instant.EPOCH;
        this.receivedByName = PLACEHOLDER_RECEIVER;
        this.sessionBehavior = SessionBehavior.COLABORADOR;
    }

    public static Discharge draft(
            long groomingSessionId,
            long appointmentId,
            long petId,
            @Nullable Long stylistUserId,
            Status draftStatus,
            Instant deliveredAt) {
        var discharge = new Discharge();
        discharge.groomingSessionId = groomingSessionId;
        discharge.appointmentId = appointmentId;
        discharge.petId = petId;
        discharge.stylistUserId = stylistUserId;
        discharge.status = draftStatus;
        discharge.deliveredAt = deliveredAt;
        discharge.receivedByName = PLACEHOLDER_RECEIVER;
        discharge.sessionBehavior = SessionBehavior.COLABORADOR;
        discharge.sensitiveDrying = false;
        discharge.sensitiveNailTrim = false;
        discharge.sensitivePaws = false;
        discharge.sensitiveFaceEars = false;
        discharge.vetSuggestion = false;
        discharge.ownerAccepted = false;
        return discharge;
    }

    public Long getGroomingSessionId() {
        return groomingSessionId;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public Long getPetId() {
        return petId;
    }

    public @Nullable Long getStylistUserId() {
        return stylistUserId;
    }

    public Status requireStatus() {
        return Objects.requireNonNull(status, "status");
    }

    public DischargeStatus apiStatus() {
        return DischargeStatus.fromDbName(requireStatus().getName());
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public String getReceivedByName() {
        return receivedByName;
    }

    public @Nullable String getReceivedByDocument() {
        return receivedByDocument;
    }

    public SessionBehavior getSessionBehavior() {
        return sessionBehavior;
    }

    public @Nullable String getBehaviorNotes() {
        return behaviorNotes;
    }

    public boolean isSensitiveDrying() {
        return sensitiveDrying;
    }

    public boolean isSensitiveNailTrim() {
        return sensitiveNailTrim;
    }

    public boolean isSensitivePaws() {
        return sensitivePaws;
    }

    public boolean isSensitiveFaceEars() {
        return sensitiveFaceEars;
    }

    public @Nullable String getFindingsDuringService() {
        return findingsDuringService;
    }

    public @Nullable String getBrushingFrequency() {
        return brushingFrequency;
    }

    public @Nullable LocalDate getNextAppointmentSuggested() {
        return nextAppointmentSuggested;
    }

    public boolean isVetSuggestion() {
        return vetSuggestion;
    }

    public @Nullable String getVetSuggestionReason() {
        return vetSuggestionReason;
    }

    public @Nullable String getOtherObservations() {
        return otherObservations;
    }

    public @Nullable CareRecommendation getCareRecommendation() {
        return careRecommendation;
    }

    public @Nullable String getFinalStyleNotes() {
        return finalStyleNotes;
    }

    public boolean isOwnerAccepted() {
        return ownerAccepted;
    }

    public @Nullable Instant getAcceptedAt() {
        return acceptedAt;
    }

    public @Nullable String getNotes() {
        return notes;
    }

    public List<DischargeAction> allowedActions() {
        if (apiStatus() == DischargeStatus.DRAFT) {
            return List.copyOf(EnumSet.of(DischargeAction.UPDATE, DischargeAction.REGISTER));
        }
        return List.of();
    }

    /**
     * Updates editable draft fields.
     *
     * @return {@code true} when any persisted field changed
     */
    public boolean updateDraft(
            Instant deliveredAt,
            String receivedByName,
            @Nullable String receivedByDocument,
            SessionBehavior sessionBehavior,
            @Nullable String behaviorNotes,
            boolean sensitiveDrying,
            boolean sensitiveNailTrim,
            boolean sensitivePaws,
            boolean sensitiveFaceEars,
            @Nullable String findingsDuringService,
            @Nullable String brushingFrequency,
            @Nullable LocalDate nextAppointmentSuggested,
            boolean vetSuggestion,
            @Nullable String vetSuggestionReason,
            @Nullable String otherObservations,
            @Nullable CareRecommendation careRecommendation,
            @Nullable String finalStyleNotes,
            @Nullable String notes) {
        requireDraft();
        validateVetReason(vetSuggestion, vetSuggestionReason);

        boolean changed = false;
        if (!Objects.equals(this.deliveredAt, deliveredAt)) {
            this.deliveredAt = deliveredAt;
            changed = true;
        }
        var name = requireReceiverName(receivedByName);
        if (!Objects.equals(this.receivedByName, name)) {
            this.receivedByName = name;
            changed = true;
        }
        var document = blankToNull(receivedByDocument);
        if (document != null && document.length() > 30) {
            throw new InvalidRequestException(
                    "receivedByDocument", "INVALID_LENGTH", "El documento de quien recibe es demasiado largo.");
        }
        if (!Objects.equals(this.receivedByDocument, document)) {
            this.receivedByDocument = document;
            changed = true;
        }
        if (this.sessionBehavior != sessionBehavior) {
            this.sessionBehavior = sessionBehavior;
            changed = true;
        }
        changed |= setText("behaviorNotes", v -> this.behaviorNotes = v, this.behaviorNotes, behaviorNotes, 4000);
        if (this.sensitiveDrying != sensitiveDrying) {
            this.sensitiveDrying = sensitiveDrying;
            changed = true;
        }
        if (this.sensitiveNailTrim != sensitiveNailTrim) {
            this.sensitiveNailTrim = sensitiveNailTrim;
            changed = true;
        }
        if (this.sensitivePaws != sensitivePaws) {
            this.sensitivePaws = sensitivePaws;
            changed = true;
        }
        if (this.sensitiveFaceEars != sensitiveFaceEars) {
            this.sensitiveFaceEars = sensitiveFaceEars;
            changed = true;
        }
        changed |= setText(
                "findingsDuringService",
                v -> this.findingsDuringService = v,
                this.findingsDuringService,
                findingsDuringService,
                4000);
        var brushing = blankToNull(brushingFrequency);
        if (brushing != null && brushing.length() > 120) {
            throw new InvalidRequestException(
                    "brushingFrequency", "INVALID_LENGTH", "La frecuencia de cepillado es demasiado larga.");
        }
        if (!Objects.equals(this.brushingFrequency, brushing)) {
            this.brushingFrequency = brushing;
            changed = true;
        }
        if (!Objects.equals(this.nextAppointmentSuggested, nextAppointmentSuggested)) {
            this.nextAppointmentSuggested = nextAppointmentSuggested;
            changed = true;
        }
        if (this.vetSuggestion != vetSuggestion) {
            this.vetSuggestion = vetSuggestion;
            changed = true;
        }
        var reason = blankToNull(vetSuggestionReason);
        if (!Objects.equals(this.vetSuggestionReason, reason)) {
            this.vetSuggestionReason = reason;
            changed = true;
        }
        changed |= setText(
                "otherObservations", v -> this.otherObservations = v, this.otherObservations, otherObservations, 4000);
        var currentCareId = this.careRecommendation != null ? this.careRecommendation.getId() : null;
        var newCareId = careRecommendation != null ? careRecommendation.getId() : null;
        if (!Objects.equals(currentCareId, newCareId)) {
            this.careRecommendation = careRecommendation;
            changed = true;
        }
        changed |=
                setText("finalStyleNotes", v -> this.finalStyleNotes = v, this.finalStyleNotes, finalStyleNotes, 4000);
        changed |= setText("notes", v -> this.notes = v, this.notes, notes, 4000);
        return changed;
    }

    /**
     * Registers delivery (DRAFT → DELIVERED).
     *
     * @return {@code true} when any persisted field changed
     */
    public boolean register(Status deliveredStatus, Instant deliveredAt, boolean ownerAccepted, Instant now) {
        requireDraft();
        var name = receivedByName.strip();
        if (name.isEmpty() || PLACEHOLDER_RECEIVER.equalsIgnoreCase(name)) {
            throw new InvalidRequestException(
                    "receivedByName", "REQUIRED", "Indica el nombre de quien recibe la mascota.");
        }
        validateVetReason(vetSuggestion, vetSuggestionReason);

        boolean changed = false;
        if (!Objects.equals(this.deliveredAt, deliveredAt)) {
            this.deliveredAt = deliveredAt;
            changed = true;
        }
        if (this.status == null || !this.status.getId().equals(deliveredStatus.getId())) {
            this.status = deliveredStatus;
            changed = true;
        }
        if (ownerAccepted) {
            if (!this.ownerAccepted) {
                this.ownerAccepted = true;
                changed = true;
            }
            if (this.acceptedAt == null) {
                this.acceptedAt = now;
                changed = true;
            }
        }
        return changed;
    }

    private void requireDraft() {
        if (apiStatus() != DischargeStatus.DRAFT) {
            throw new BusinessRuleException(DischargeError.INVALID_STATUS_TRANSITION);
        }
    }

    private static String requireReceiverName(String receivedByName) {
        var name = receivedByName.strip();
        if (name.isEmpty()) {
            throw new InvalidRequestException(
                    "receivedByName", "REQUIRED", "El nombre de quien recibe es obligatorio.");
        }
        if (name.length() > 120) {
            throw new InvalidRequestException(
                    "receivedByName", "INVALID_LENGTH", "El nombre de quien recibe es demasiado largo.");
        }
        return name;
    }

    private static void validateVetReason(boolean vetSuggestion, @Nullable String reason) {
        if (vetSuggestion && blankToNull(reason) == null) {
            throw new InvalidRequestException(
                    "vetSuggestionReason", "REQUIRED", "Indica el motivo de la sugerencia veterinaria.");
        }
    }

    private static boolean setText(
            String field,
            java.util.function.Consumer<@Nullable String> setter,
            @Nullable String current,
            @Nullable String incoming,
            int maxLen) {
        var value = blankToNull(incoming);
        if (value != null && value.length() > maxLen) {
            throw new InvalidRequestException(field, "INVALID_LENGTH", "El texto es demasiado largo.");
        }
        if (!Objects.equals(current, value)) {
            setter.accept(value);
            return true;
        }
        return false;
    }

    private static @Nullable String blankToNull(@Nullable String value) {
        if (value == null) {
            return null;
        }
        var trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

package com.ramiaka.grooming.grooming.model.session;

import com.ramiaka.grooming.catalog.model.status.Status;
import com.ramiaka.grooming.grooming.model.session.enums.GroomingSessionStatus;
import com.ramiaka.grooming.shared.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

@Entity
@Table(schema = "business", name = "attention")
public class GroomingSession extends BaseEntity {

    @Column(name = "appointment_id", nullable = false, unique = true, updatable = false)
    private Long appointmentId;

    @Column(name = "intake_id", nullable = false, unique = true, updatable = false)
    private Long admissionId;

    @Column(name = "pet_id", nullable = false, updatable = false)
    private Long petId;

    @Column(name = "service_category_id", nullable = false, updatable = false)
    private Long serviceCategoryId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "status_id", nullable = false)
    private @Nullable Status status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private @Nullable Instant finishedAt;

    @Column(columnDefinition = "text")
    private @Nullable String notes;

    protected GroomingSession() {
        this.appointmentId = 0L;
        this.admissionId = 0L;
        this.petId = 0L;
        this.serviceCategoryId = 0L;
        this.startedAt = Instant.EPOCH;
    }

    public static GroomingSession open(
            long appointmentId,
            long admissionId,
            long petId,
            long serviceCategoryId,
            Status status,
            Instant startedAt) {
        var session = new GroomingSession();
        session.appointmentId = appointmentId;
        session.admissionId = admissionId;
        session.petId = petId;
        session.serviceCategoryId = serviceCategoryId;
        session.status = status;
        session.startedAt = startedAt;
        return session;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public Long getAdmissionId() {
        return admissionId;
    }

    public Long getPetId() {
        return petId;
    }

    public Long getServiceCategoryId() {
        return serviceCategoryId;
    }

    public Status requireStatus() {
        return Objects.requireNonNull(status, "status");
    }

    public GroomingSessionStatus apiStatus() {
        return GroomingSessionStatus.fromDbName(requireStatus().getName());
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public @Nullable Instant getFinishedAt() {
        return finishedAt;
    }

    public @Nullable String getNotes() {
        return notes;
    }

    /**
     * Marks the session as in progress in BD ({@code EN PROGRESO}); clears {@code finished_at}.
     *
     * @return {@code true} when any persisted field changed
     */
    public boolean markInProgress(Status inProgressStatus) {
        boolean changed = false;
        if (this.status == null || !this.status.getId().equals(inProgressStatus.getId())) {
            this.status = inProgressStatus;
            changed = true;
        }
        if (this.finishedAt != null) {
            this.finishedAt = null;
            changed = true;
        }
        return changed;
    }

    /**
     * Marks the session as finished in BD ({@code FINALIZADO} + {@code finished_at}).
     *
     * @return {@code true} when any persisted field changed
     */
    public boolean finish(Status finishedStatus, Instant finishedAt, @Nullable String notes) {
        boolean changed = false;
        if (this.status == null || !this.status.getId().equals(finishedStatus.getId())) {
            this.status = finishedStatus;
            changed = true;
        }
        if (this.finishedAt == null) {
            this.finishedAt = finishedAt;
            changed = true;
        }
        var normalized = blankToNull(notes);
        if (normalized != null && !Objects.equals(this.notes, normalized)) {
            this.notes = normalized;
            changed = true;
        }
        return changed;
    }

    private static @Nullable String blankToNull(@Nullable String value) {
        if (value == null) {
            return null;
        }
        var trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

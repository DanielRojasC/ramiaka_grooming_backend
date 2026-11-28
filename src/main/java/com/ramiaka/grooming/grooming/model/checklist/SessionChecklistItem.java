package com.ramiaka.grooming.grooming.model.checklist;

import com.ramiaka.grooming.catalog.model.status.Status;
import com.ramiaka.grooming.grooming.model.checklist.enums.ChecklistItemStatus;
import com.ramiaka.grooming.grooming.model.session.GroomingSession;
import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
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
@Table(schema = "business", name = "attention_checklist")
public class SessionChecklistItem extends BaseEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "attention_id", nullable = false, updatable = false)
    private @Nullable GroomingSession session;

    @Column(name = "service_step_id", nullable = false, updatable = false)
    private Long serviceStepId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "status_id", nullable = false)
    private @Nullable Status status;

    @Column(name = "is_done", nullable = false)
    private boolean done;

    @Column(name = "is_skipped", nullable = false)
    private boolean skipped;

    @Column(columnDefinition = "text")
    private @Nullable String notes;

    @Column(name = "started_at")
    private @Nullable Instant startedAt;

    @Column(name = "completed_at")
    private @Nullable Instant completedAt;

    protected SessionChecklistItem() {
        this.serviceStepId = 0L;
    }

    public static SessionChecklistItem pending(GroomingSession session, long serviceStepId, Status status) {
        var item = new SessionChecklistItem();
        item.session = session;
        item.serviceStepId = serviceStepId;
        item.status = status;
        item.done = false;
        item.skipped = false;
        return item;
    }

    public GroomingSession requireSession() {
        return Objects.requireNonNull(session, "session");
    }

    public Long getServiceStepId() {
        return serviceStepId;
    }

    public Status requireStatus() {
        return Objects.requireNonNull(status, "status");
    }

    public boolean isDone() {
        return done;
    }

    public boolean isSkipped() {
        return skipped;
    }

    public @Nullable String getNotes() {
        return notes;
    }

    public @Nullable Instant getStartedAt() {
        return startedAt;
    }

    public @Nullable Instant getCompletedAt() {
        return completedAt;
    }

    public ChecklistItemStatus apiStatus() {
        return ChecklistItemStatus.from(done, skipped, requireStatus().getName());
    }

    /**
     * Applies a full replace of the editable checklist fields.
     *
     * @return {@code true} when any persisted field changed
     */
    public boolean applyUpdate(
            boolean done,
            boolean skipped,
            @Nullable String notes,
            Status pendingStatus,
            Status finishedStatus,
            Instant now) {
        if (done && skipped) {
            throw new InvalidRequestException(
                    "skipped", "INVALID_COMBINATION", "Un paso no puede estar hecho y omitido a la vez.");
        }

        boolean changed = false;
        if (this.done != done) {
            this.done = done;
            changed = true;
        }
        if (this.skipped != skipped) {
            this.skipped = skipped;
            changed = true;
        }

        var normalizedNotes = blankToNull(notes);
        if (!Objects.equals(this.notes, normalizedNotes)) {
            this.notes = normalizedNotes;
            changed = true;
        }

        if (done || skipped) {
            if (this.status == null || !this.status.getId().equals(finishedStatus.getId())) {
                this.status = finishedStatus;
                changed = true;
            }
            if (this.startedAt == null) {
                this.startedAt = now;
                changed = true;
            }
            if (this.completedAt == null) {
                this.completedAt = now;
                changed = true;
            }
        } else {
            if (this.status == null || !this.status.getId().equals(pendingStatus.getId())) {
                this.status = pendingStatus;
                changed = true;
            }
            if (this.completedAt != null) {
                this.completedAt = null;
                changed = true;
            }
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

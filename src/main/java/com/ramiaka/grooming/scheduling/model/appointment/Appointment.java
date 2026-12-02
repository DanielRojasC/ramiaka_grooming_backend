package com.ramiaka.grooming.scheduling.model.appointment;

import com.ramiaka.grooming.catalog.model.status.Status;
import com.ramiaka.grooming.scheduling.exception.enums.SchedulingError;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentAction;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentStatus;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

@Entity
@Table(schema = "business", name = "appointment")
public class Appointment extends BaseEntity {

    @Column(name = "client_id", nullable = false, updatable = false)
    private Long clientId;

    @Column(name = "pet_id", nullable = false, updatable = false)
    private Long petId;

    @Column(name = "service_category_id", nullable = false)
    private Long serviceCategoryId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "status_id", nullable = false)
    private @Nullable Status status;

    @Column(name = "scheduled_date", nullable = false)
    private LocalDate scheduledDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time")
    private @Nullable LocalTime endTime;

    @Column(name = "estimated_duration_min")
    private @Nullable Short estimatedDurationMin;

    @Column(length = 200)
    private @Nullable String address;

    @Column(length = 100)
    private @Nullable String neighborhood;

    @Column(length = 100)
    private @Nullable String city;

    @Column(name = "location_notes", columnDefinition = "text")
    private @Nullable String locationNotes;

    @Column(name = "cancellation_reason_id")
    private @Nullable Long cancellationReasonId;

    @Column(name = "cancellation_notes", columnDefinition = "text")
    private @Nullable String cancellationNotes;

    @Column(columnDefinition = "text")
    private @Nullable String notes;

    @Column(name = "google_calendar_event_id", length = 128)
    private @Nullable String googleCalendarEventId;

    protected Appointment() {
        this.clientId = 0L;
        this.petId = 0L;
        this.serviceCategoryId = 0L;
        this.scheduledDate = LocalDate.EPOCH;
        this.startTime = LocalTime.MIDNIGHT;
    }

    public static Appointment schedule(
            long clientId,
            long petId,
            long serviceCategoryId,
            Status status,
            LocalDate scheduledDate,
            LocalTime startTime,
            @Nullable LocalTime endTime,
            @Nullable Short estimatedDurationMin,
            @Nullable String notes) {
        var appointment = new Appointment();
        appointment.clientId = clientId;
        appointment.petId = petId;
        appointment.serviceCategoryId = serviceCategoryId;
        appointment.status = status;
        appointment.scheduledDate = scheduledDate;
        appointment.startTime = startTime;
        appointment.endTime = endTime;
        appointment.estimatedDurationMin = estimatedDurationMin;
        appointment.notes = notes;
        return appointment;
    }

    public static Appointment walkIn(
            long clientId,
            long petId,
            long serviceCategoryId,
            Status status,
            LocalDate scheduledDate,
            LocalTime startTime,
            String notes) {
        return schedule(clientId, petId, serviceCategoryId, status, scheduledDate, startTime, null, null, notes);
    }

    public void reschedule(
            long serviceCategoryId,
            LocalDate scheduledDate,
            LocalTime startTime,
            @Nullable LocalTime endTime,
            @Nullable Short estimatedDurationMin,
            @Nullable String notes) {
        requireEditable();
        this.serviceCategoryId = serviceCategoryId;
        this.scheduledDate = scheduledDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.estimatedDurationMin = estimatedDurationMin;
        this.notes = notes;
    }

    public void cancel(Status cancelledStatus, @Nullable Long reasonId, @Nullable String cancellationNotes) {
        requireEditable();
        this.status = cancelledStatus;
        this.cancellationReasonId = reasonId;
        this.cancellationNotes = cancellationNotes;
    }

    public void markNoShow(Status noShowStatus, @Nullable String notes) {
        requireEditable();
        this.status = noShowStatus;
        if (notes != null && !notes.isBlank()) {
            this.notes = notes;
        }
    }

    public void markInProgress(Status inProgressStatus) {
        if (apiStatus() != AppointmentStatus.NOT_STARTED) {
            throw new BusinessRuleException(SchedulingError.INVALID_STATUS_TRANSITION);
        }
        this.status = inProgressStatus;
    }

    /**
     * Reverts {@code IN_PROGRESS} → {@code NOT_STARTED}. Idempotent if already not started.
     *
     * @return {@code true} if the status changed
     */
    public boolean revertToNotStarted(Status notStartedStatus) {
        var current = apiStatus();
        if (current == AppointmentStatus.NOT_STARTED) {
            return false;
        }
        if (current != AppointmentStatus.IN_PROGRESS) {
            throw new BusinessRuleException(SchedulingError.INVALID_STATUS_TRANSITION);
        }
        this.status = notStartedStatus;
        return true;
    }

    /** @return {@code true} if the status changed to completed. */
    public boolean markCompleted(Status completedStatus) {
        var current = apiStatus();
        if (current == AppointmentStatus.COMPLETED) {
            return false;
        }
        if (current != AppointmentStatus.IN_PROGRESS) {
            throw new BusinessRuleException(SchedulingError.INVALID_STATUS_TRANSITION);
        }
        this.status = completedStatus;
        return true;
    }

    /**
     * Soft-void (ADR 0018). Already {@code VOIDED} is a no-op ({@code false}).
     *
     * @return {@code true} if the status changed to voided
     */
    public boolean voidAppointment(Status voidedStatus) {
        var current = apiStatus();
        if (current == AppointmentStatus.VOIDED) {
            return false;
        }
        if (current != AppointmentStatus.CANCELLED && current != AppointmentStatus.NO_SHOW) {
            throw new BusinessRuleException(SchedulingError.INVALID_STATUS_TRANSITION);
        }
        this.status = voidedStatus;
        return true;
    }

    public List<AppointmentAction> allowedActions() {
        return switch (apiStatus()) {
            case NOT_STARTED ->
                List.copyOf(EnumSet.of(AppointmentAction.UPDATE, AppointmentAction.CANCEL, AppointmentAction.NO_SHOW));
            case CANCELLED, NO_SHOW -> List.of(AppointmentAction.VOID);
            default -> List.of();
        };
    }

    private void requireEditable() {
        if (apiStatus() != AppointmentStatus.NOT_STARTED) {
            throw new BusinessRuleException(SchedulingError.INVALID_STATUS_TRANSITION);
        }
    }

    public Long getClientId() {
        return clientId;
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

    public AppointmentStatus apiStatus() {
        return AppointmentStatus.fromDbName(requireStatus().getName());
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public @Nullable LocalTime getEndTime() {
        return endTime;
    }

    public @Nullable Short getEstimatedDurationMin() {
        return estimatedDurationMin;
    }

    public @Nullable Long getCancellationReasonId() {
        return cancellationReasonId;
    }

    public @Nullable String getCancellationNotes() {
        return cancellationNotes;
    }

    public @Nullable String getNotes() {
        return notes;
    }

    public @Nullable String getGoogleCalendarEventId() {
        return googleCalendarEventId;
    }

    public void attachGoogleCalendarEventId(String eventId) {
        this.googleCalendarEventId = eventId;
    }

    public void clearGoogleCalendarEventId() {
        this.googleCalendarEventId = null;
    }

    /** Inclusive window start for overlap checks. */
    public LocalTime windowStart() {
        return startTime;
    }

    /** Exclusive-ish window end: endTime, or start + duration, or start + 60m. */
    public LocalTime windowEnd() {
        if (endTime != null) {
            return endTime;
        }
        var minutes = estimatedDurationMin != null && estimatedDurationMin > 0 ? estimatedDurationMin.intValue() : 60;
        return startTime.plusMinutes(minutes);
    }

    public static boolean windowsOverlap(LocalTime aStart, LocalTime aEnd, LocalTime bStart, LocalTime bEnd) {
        return aStart.isBefore(bEnd) && bStart.isBefore(aEnd);
    }

    public static Set<AppointmentStatus> conflictingStatuses() {
        return EnumSet.of(AppointmentStatus.NOT_STARTED, AppointmentStatus.IN_PROGRESS);
    }
}

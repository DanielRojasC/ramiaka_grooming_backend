package com.ramiaka.grooming.scheduling.model.appointment;

import com.ramiaka.grooming.catalog.model.status.Status;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentStatus;
import com.ramiaka.grooming.shared.persistence.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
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

    protected Appointment() {
        this.clientId = 0L;
        this.petId = 0L;
        this.serviceCategoryId = 0L;
        this.scheduledDate = LocalDate.EPOCH;
        this.startTime = LocalTime.MIDNIGHT;
    }

    public static Appointment walkIn(
            long clientId,
            long petId,
            long serviceCategoryId,
            Status status,
            LocalDate scheduledDate,
            LocalTime startTime,
            String notes) {
        var appointment = new Appointment();
        appointment.clientId = clientId;
        appointment.petId = petId;
        appointment.serviceCategoryId = serviceCategoryId;
        appointment.status = status;
        appointment.scheduledDate = scheduledDate;
        appointment.startTime = startTime;
        appointment.notes = notes;
        return appointment;
    }

    public void markInProgress(Status inProgressStatus) {
        this.status = inProgressStatus;
    }

    /** @return {@code true} if the status changed to completed. */
    public boolean markCompleted(Status completedStatus) {
        if (status != null && Objects.equals(status.getId(), completedStatus.getId())) {
            return false;
        }
        this.status = completedStatus;
        return true;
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

    public @Nullable String getNotes() {
        return notes;
    }
}

package com.ramiaka.grooming.scheduling.controller.dto;

import com.ramiaka.grooming.scheduling.model.appointment.Appointment;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentAction;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record AppointmentDetailResponse(
        Long id,
        Long petId,
        String petName,
        Long clientId,
        String clientName,
        Long serviceCategoryId,
        @Nullable String serviceCategoryName,
        LocalDate scheduledDate,
        LocalTime startTime,
        @Nullable LocalTime endTime,
        @Nullable Short estimatedDurationMin,
        AppointmentStatus status,
        String statusName,
        @Nullable String notes,
        @Nullable Long cancellationReasonId,
        @Nullable String cancellationNotes,
        List<AppointmentAction> allowedActions,
        String version,
        @Nullable LinkedAdmissionSummary admission,
        @Nullable LinkedGroomingSessionSummary groomingSession,
        @Nullable LinkedDischargeSummary discharge) {

    public static AppointmentDetailResponse from(
            Appointment appointment,
            String petName,
            String clientName,
            @Nullable String serviceCategoryName,
            @Nullable LinkedAdmissionSummary admission,
            @Nullable LinkedGroomingSessionSummary groomingSession,
            @Nullable LinkedDischargeSummary discharge) {
        return new AppointmentDetailResponse(
                appointment.getId(),
                appointment.getPetId(),
                petName,
                appointment.getClientId(),
                clientName,
                appointment.getServiceCategoryId(),
                serviceCategoryName,
                appointment.getScheduledDate(),
                appointment.getStartTime(),
                appointment.getEndTime(),
                appointment.getEstimatedDurationMin(),
                appointment.apiStatus(),
                appointment.requireStatus().getName(),
                appointment.getNotes(),
                appointment.getCancellationReasonId(),
                appointment.getCancellationNotes(),
                appointment.allowedActions(),
                appointment.versionToken(),
                admission,
                groomingSession,
                discharge);
    }
}

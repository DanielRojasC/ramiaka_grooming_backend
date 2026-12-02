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
        @Nullable String googleCalendarEventId,
        String version,
        @Nullable LinkedAdmissionSummary admission,
        @Nullable LinkedGroomingSessionSummary groomingSession,
        @Nullable LinkedDischargeSummary discharge,
        @Nullable String calendarSyncNotice) {

    public static AppointmentDetailResponse from(
            Appointment appointment,
            String petName,
            String clientName,
            @Nullable String serviceCategoryName,
            @Nullable LinkedAdmissionSummary admission,
            @Nullable LinkedGroomingSessionSummary groomingSession,
            @Nullable LinkedDischargeSummary discharge) {
        return from(appointment, petName, clientName, serviceCategoryName, admission, groomingSession, discharge, null);
    }

    public static AppointmentDetailResponse from(
            Appointment appointment,
            String petName,
            String clientName,
            @Nullable String serviceCategoryName,
            @Nullable LinkedAdmissionSummary admission,
            @Nullable LinkedGroomingSessionSummary groomingSession,
            @Nullable LinkedDischargeSummary discharge,
            @Nullable String calendarSyncNotice) {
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
                appointment.getGoogleCalendarEventId(),
                appointment.versionToken(),
                admission,
                groomingSession,
                discharge,
                calendarSyncNotice);
    }

    public AppointmentDetailResponse withCalendarSyncNotice(@Nullable String notice) {
        return new AppointmentDetailResponse(
                id,
                petId,
                petName,
                clientId,
                clientName,
                serviceCategoryId,
                serviceCategoryName,
                scheduledDate,
                startTime,
                endTime,
                estimatedDurationMin,
                status,
                statusName,
                notes,
                cancellationReasonId,
                cancellationNotes,
                allowedActions,
                googleCalendarEventId,
                version,
                admission,
                groomingSession,
                discharge,
                notice);
    }
}

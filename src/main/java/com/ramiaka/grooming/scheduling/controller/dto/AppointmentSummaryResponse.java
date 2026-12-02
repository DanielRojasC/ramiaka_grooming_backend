package com.ramiaka.grooming.scheduling.controller.dto;

import com.ramiaka.grooming.scheduling.model.appointment.Appointment;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentAction;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record AppointmentSummaryResponse(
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
        @Nullable Long admissionId,
        @Nullable Long groomingSessionId,
        @Nullable String groomingSessionStatus,
        @Nullable String groomingSessionStatusName,
        @Nullable Long dischargeId,
        @Nullable String dischargeStatus,
        @Nullable String dischargeStatusName,
        List<AppointmentAction> allowedActions,
        @Nullable String googleCalendarEventId,
        String version) {

    public static AppointmentSummaryResponse from(
            Appointment appointment,
            String petName,
            String clientName,
            @Nullable String serviceCategoryName,
            @Nullable Long admissionId,
            @Nullable Long groomingSessionId,
            @Nullable String groomingSessionStatus,
            @Nullable String groomingSessionStatusName,
            @Nullable Long dischargeId,
            @Nullable String dischargeStatus,
            @Nullable String dischargeStatusName) {
        return new AppointmentSummaryResponse(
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
                admissionId,
                groomingSessionId,
                groomingSessionStatus,
                groomingSessionStatusName,
                dischargeId,
                dischargeStatus,
                dischargeStatusName,
                appointment.allowedActions(),
                appointment.getGoogleCalendarEventId(),
                appointment.versionToken());
    }
}

package com.ramiaka.grooming.scheduling.controller.dto;

import com.ramiaka.grooming.scheduling.model.appointment.Appointment;
import com.ramiaka.grooming.scheduling.model.appointment.enums.AppointmentStatus;
import java.time.LocalDate;
import java.time.LocalTime;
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
        AppointmentStatus status,
        String statusName,
        @Nullable String notes,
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
                appointment.apiStatus(),
                appointment.requireStatus().getName(),
                appointment.getNotes(),
                appointment.versionToken(),
                admission,
                groomingSession,
                discharge);
    }
}

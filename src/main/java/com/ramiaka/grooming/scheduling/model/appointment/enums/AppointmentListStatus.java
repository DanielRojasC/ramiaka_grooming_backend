package com.ramiaka.grooming.scheduling.model.appointment.enums;

/** Filter for {@code GET /appointments}. */
public enum AppointmentListStatus {
    NOT_STARTED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    NO_SHOW,
    ALL
}

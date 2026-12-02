package com.ramiaka.grooming.scheduling.model.appointment.enums;

/** Filter for {@code GET /appointments}. */
public enum AppointmentListStatus {
    /** Programadas + en curso ({@code NOT_STARTED} + {@code IN_PROGRESS}). Default API (ADR 0018). */
    ACTIVE,
    NOT_STARTED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    NO_SHOW,
    /** All visible statuses; excludes {@code VOIDED}/{@code ELIMINADO}. */
    ALL
}

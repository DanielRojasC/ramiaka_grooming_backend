package com.ramiaka.grooming.scheduling.model.appointment.enums;

/** Actions returned in {@code allowedActions} for Agenda CRUD. */
public enum AppointmentAction {
    UPDATE,
    CANCEL,
    NO_SHOW,
    /** Soft-void of CANCELLED / NO_SHOW (ADR 0018). */
    VOID
}

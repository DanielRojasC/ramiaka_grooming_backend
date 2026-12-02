package com.ramiaka.grooming.scheduling;

public interface SchedulingApi {

    AppointmentSnapshot createWalkIn(WalkInAppointmentCommand command);

    AppointmentSnapshot requireForAdmission(long appointmentId, long petId, long clientId);

    void markInProgress(long appointmentId);

    /**
     * Reverts {@code EN PROGRESO} → {@code SIN INICIAR} after admission void (ADR 0012). Idempotent
     * if already {@code SIN INICIAR}; other statuses → business rule error.
     */
    void revertToNotStarted(long appointmentId);

    /** Marks the appointment {@code FINALIZADO} / API {@code COMPLETED}. Idempotent if already completed. */
    void complete(long appointmentId);
}

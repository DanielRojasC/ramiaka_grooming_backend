package com.ramiaka.grooming.scheduling;

public interface SchedulingApi {

    AppointmentSnapshot createWalkIn(WalkInAppointmentCommand command);

    AppointmentSnapshot requireForAdmission(long appointmentId, long petId, long clientId);

    void markInProgress(long appointmentId);

    /** Marks the appointment {@code FINALIZADO} / API {@code COMPLETED}. Idempotent if already completed. */
    void complete(long appointmentId);
}

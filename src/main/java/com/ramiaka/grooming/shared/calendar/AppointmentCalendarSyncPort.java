package com.ramiaka.grooming.shared.calendar;

/**
 * Best-effort Google Calendar sync. Implementations must not throw to callers for Google failures;
 * scheduling invokes this after the appointment transaction commits.
 */
public interface AppointmentCalendarSyncPort {

    boolean isConnected(long userId);

    void upsertAppointmentEvent(AppointmentCalendarUpsertCommand command);

    void deleteAppointmentEvent(AppointmentCalendarDeleteCommand command);
}

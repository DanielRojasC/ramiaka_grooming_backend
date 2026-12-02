package com.ramiaka.grooming.scheduling;

import org.jspecify.annotations.Nullable;

/**
 * Thin port for Google Calendar event id linkage on appointments (ADR 0017). Kept separate from
 * {@link SchedulingApi} so calendar sync can persist event ids without a bean cycle through
 * {@code SchedulingServiceImpl}.
 */
public interface AppointmentCalendarLinkApi {

    /**
     * Snapshot used by calendar sync after appointment commit (race-safe re-read).
     *
     * @param googleCalendarEventId current event id, or {@code null} if never synced
     * @param terminal {@code true} when status is CANCELLED or NO_SHOW (event must not remain)
     */
    record AppointmentCalendarLinkState(
            long appointmentId, @Nullable String googleCalendarEventId, boolean terminal) {}

    /** Re-reads link state for best-effort sync after commit. */
    @Nullable
    AppointmentCalendarLinkState findCalendarLinkState(long appointmentId);

    /**
     * Persists Google Calendar event id after best-effort sync.
     *
     * @return {@code false} when the appointment is CANCELLED/NO_SHOW (caller must delete the Google
     *     event); {@code true} when the id was stored
     */
    boolean attachGoogleCalendarEventId(long appointmentId, String eventId);

    /** Clears Google Calendar event id after cancel/no-show sync. */
    void clearGoogleCalendarEventId(long appointmentId);
}

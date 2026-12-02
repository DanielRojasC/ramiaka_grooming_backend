package com.ramiaka.grooming.integration.service.impl;

import com.ramiaka.grooming.integration.config.GoogleCalendarProperties;
import com.ramiaka.grooming.integration.model.GoogleCalendarCredential;
import com.ramiaka.grooming.integration.repository.GoogleCalendarCredentialRepository;
import com.ramiaka.grooming.integration.service.support.GoogleCalendarClient;
import com.ramiaka.grooming.integration.service.support.GoogleCalendarCredentialStore;
import com.ramiaka.grooming.scheduling.AppointmentCalendarLinkApi;
import com.ramiaka.grooming.scheduling.AppointmentCalendarLinkApi.AppointmentCalendarLinkState;
import com.ramiaka.grooming.shared.calendar.AppointmentCalendarDeleteCommand;
import com.ramiaka.grooming.shared.calendar.AppointmentCalendarSyncPort;
import com.ramiaka.grooming.shared.calendar.AppointmentCalendarUpsertCommand;
import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

/**
 * Best-effort Google Calendar sync. Google HTTP calls stay outside write transactions; only
 * credential refresh persistence and appointment event-id attach/clear use short repository TXs
 * ({@code REQUIRES_NEW}) so they commit when invoked from scheduling {@code afterCommit} hooks.
 */
@Service
@Primary
public class GoogleAppointmentCalendarSyncPort implements AppointmentCalendarSyncPort {

    private static final Logger log = LoggerFactory.getLogger(GoogleAppointmentCalendarSyncPort.class);
    private static final int DELETE_EVENT_ID_RETRIES = 5;
    private static final long DELETE_EVENT_ID_RETRY_MS = 200L;

    private final GoogleCalendarProperties properties;
    private final GoogleCalendarCredentialRepository credentials;
    private final GoogleCalendarCredentialStore credentialStore;
    private final GoogleCalendarClient googleClient;
    private final AppointmentCalendarLinkApi calendarLinks;

    public GoogleAppointmentCalendarSyncPort(
            GoogleCalendarProperties properties,
            GoogleCalendarCredentialRepository credentials,
            GoogleCalendarCredentialStore credentialStore,
            GoogleCalendarClient googleClient,
            AppointmentCalendarLinkApi calendarLinks) {
        this.properties = properties;
        this.credentials = credentials;
        this.credentialStore = credentialStore;
        this.googleClient = googleClient;
        this.calendarLinks = calendarLinks;
    }

    @Override
    public boolean isConnected(long userId) {
        return properties.isConfigured() && credentials.existsById(userId);
    }

    @Override
    public void upsertAppointmentEvent(AppointmentCalendarUpsertCommand command) {
        if (!properties.isConfigured()) {
            log.debug(
                    "Google Calendar upsert skipped for appointmentId={}: Google not configured",
                    command.appointmentId());
            return;
        }
        try {
            var link = calendarLinks.findCalendarLinkState(command.appointmentId());
            if (link != null && link.terminal()) {
                // Cancel/no-show won the race against a late create/update sync.
                var eventId = resolveEventId(command.existingEventId(), link);
                log.info(
                        "Google Calendar upsert aborted (terminal) for appointmentId={}; deleting eventId={}",
                        command.appointmentId(),
                        eventId);
                deleteExistingEvent(command.actorUserId(), command.appointmentId(), eventId);
                return;
            }
            var existingEventId = resolveEventId(command.existingEventId(), link);
            var credential = credentials.findById(command.actorUserId()).orElse(null);
            if (credential == null) {
                log.info(
                        "Google Calendar upsert skipped for appointmentId={}: no credential for userId={}",
                        command.appointmentId(),
                        command.actorUserId());
                return;
            }
            var accessToken = ensureAccessToken(credential);
            var eventId = googleClient.createOrUpdateEvent(
                    accessToken,
                    existingEventId,
                    command.title(),
                    command.scheduledDate(),
                    command.startTime(),
                    command.endTime(),
                    command.description());
            log.info(
                    "Google Calendar upsert HTTP ok for appointmentId={} eventId={}", command.appointmentId(), eventId);
            link = calendarLinks.findCalendarLinkState(command.appointmentId());
            if (link != null && link.terminal()) {
                safeDeleteEvent(accessToken, command.appointmentId(), eventId);
                calendarLinks.clearGoogleCalendarEventId(command.appointmentId());
                log.info(
                        "Google Calendar event deleted after terminal re-read appointmentId={} eventId={}",
                        command.appointmentId(),
                        eventId);
                return;
            }
            if (!calendarLinks.attachGoogleCalendarEventId(command.appointmentId(), eventId)) {
                // Cancel/no-show committed between re-read and attach.
                safeDeleteEvent(accessToken, command.appointmentId(), eventId);
                calendarLinks.clearGoogleCalendarEventId(command.appointmentId());
                log.info(
                        "Google Calendar event deleted; attach rejected (terminal) appointmentId={} eventId={}",
                        command.appointmentId(),
                        eventId);
            } else {
                log.info(
                        "Google Calendar event id attached appointmentId={} eventId={}",
                        command.appointmentId(),
                        eventId);
            }
        } catch (RuntimeException ex) {
            log.warn(
                    "Google Calendar upsert failed for appointmentId={}: {}",
                    command.appointmentId(),
                    ex.getMessage(),
                    ex);
        }
    }

    @Override
    public void deleteAppointmentEvent(AppointmentCalendarDeleteCommand command) {
        if (!properties.isConfigured()) {
            log.debug(
                    "Google Calendar delete skipped for appointmentId={}: Google not configured",
                    command.appointmentId());
            return;
        }
        try {
            var link = calendarLinks.findCalendarLinkState(command.appointmentId());
            var eventId = resolveEventId(command.existingEventId(), link);
            if (eventId == null || eventId.isBlank()) {
                // Create upsert may still be attaching the id (afterCommit race).
                eventId = waitForEventId(command.appointmentId(), command.existingEventId());
            }
            if (eventId == null || eventId.isBlank()) {
                log.info(
                        "Google Calendar delete skipped for appointmentId={}: no event id after retries",
                        command.appointmentId());
                return;
            }
            log.info("Google Calendar delete starting appointmentId={} eventId={}", command.appointmentId(), eventId);
            deleteExistingEvent(command.actorUserId(), command.appointmentId(), eventId);
        } catch (RuntimeException ex) {
            log.warn(
                    "Google Calendar delete cleanup failed for appointmentId={}: {}",
                    command.appointmentId(),
                    ex.getMessage(),
                    ex);
        }
    }

    private @Nullable String waitForEventId(long appointmentId, @Nullable String commandEventId) {
        for (var attempt = 1; attempt <= DELETE_EVENT_ID_RETRIES; attempt++) {
            try {
                Thread.sleep(DELETE_EVENT_ID_RETRY_MS);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return null;
            }
            var link = calendarLinks.findCalendarLinkState(appointmentId);
            var eventId = resolveEventId(commandEventId, link);
            if (eventId != null && !eventId.isBlank()) {
                log.info(
                        "Google Calendar delete found event id on retry={} appointmentId={} eventId={}",
                        attempt,
                        appointmentId,
                        eventId);
                return eventId;
            }
        }
        return null;
    }

    private void deleteExistingEvent(long actorUserId, long appointmentId, @Nullable String eventId) {
        if (eventId == null || eventId.isBlank()) {
            calendarLinks.clearGoogleCalendarEventId(appointmentId);
            return;
        }
        var credential = credentials.findById(actorUserId).orElse(null);
        if (credential != null) {
            try {
                var accessToken = ensureAccessToken(credential);
                safeDeleteEvent(accessToken, appointmentId, eventId);
                log.info("Google Calendar delete HTTP finished appointmentId={} eventId={}", appointmentId, eventId);
            } catch (RuntimeException ex) {
                log.warn(
                        "Google Calendar delete failed for appointmentId={} eventId={}: {}",
                        appointmentId,
                        eventId,
                        ex.getMessage(),
                        ex);
            }
        } else {
            log.warn(
                    "Google Calendar delete skipped for appointmentId={}: credential missing; clearing local event id",
                    appointmentId);
        }
        calendarLinks.clearGoogleCalendarEventId(appointmentId);
        log.info("Google Calendar local event id cleared appointmentId={}", appointmentId);
    }

    private void safeDeleteEvent(String accessToken, long appointmentId, String eventId) {
        try {
            googleClient.deleteEvent(accessToken, eventId);
        } catch (RuntimeException ex) {
            log.warn(
                    "Google Calendar delete failed for appointmentId={} eventId={}: {}",
                    appointmentId,
                    eventId,
                    ex.getMessage(),
                    ex);
        }
    }

    private static @Nullable String resolveEventId(
            @Nullable String commandEventId, @Nullable AppointmentCalendarLinkState link) {
        if (commandEventId != null && !commandEventId.isBlank()) {
            return commandEventId;
        }
        if (link == null) {
            return null;
        }
        return link.googleCalendarEventId();
    }

    private String ensureAccessToken(GoogleCalendarCredential credential) {
        var access = credential.getAccessToken();
        var expires = credential.getAccessTokenExpiresAt();
        if (access != null && expires != null && expires.isAfter(Instant.now().plusSeconds(60))) {
            return access;
        }
        var refreshed = googleClient.refreshAccessToken(credential.getRefreshToken());
        var newRefresh = refreshed.refreshToken() != null ? refreshed.refreshToken() : credential.getRefreshToken();
        credential.refreshTokens(newRefresh, refreshed.accessToken(), refreshed.expiresAt(), null);
        credentialStore.save(credential);
        return refreshed.accessToken();
    }
}

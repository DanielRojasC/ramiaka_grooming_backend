package com.ramiaka.grooming.integration.controller.dto;

import com.ramiaka.grooming.integration.model.GoogleCalendarCredential;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record GoogleCalendarStatusResponse(
        boolean connected,
        @Nullable String googleEmail,
        @Nullable Instant connectedAt) {

    public static GoogleCalendarStatusResponse disconnected() {
        return new GoogleCalendarStatusResponse(false, null, null);
    }

    public static GoogleCalendarStatusResponse from(GoogleCalendarCredential credential) {
        return new GoogleCalendarStatusResponse(true, credential.getGoogleEmail(), credential.getConnectedAt());
    }
}

package com.ramiaka.grooming.integration.service.support;

import com.ramiaka.grooming.integration.config.GoogleCalendarProperties;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class GoogleCalendarClient {

    private static final Logger log = LoggerFactory.getLogger(GoogleCalendarClient.class);
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Bogota");
    private static final DateTimeFormatter OFFSET_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() {};

    private final GoogleCalendarProperties properties;
    private final RestClient restClient;

    public GoogleCalendarClient(GoogleCalendarProperties properties) {
        this.properties = properties;
        this.restClient = RestClient.builder().build();
    }

    public TokenResponse exchangeAuthorizationCode(String code, String codeVerifier, String redirectUri) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("code", code);
        form.add("client_id", properties.requireClientId());
        addClientSecretIfPresent(form);
        form.add("redirect_uri", redirectUri);
        form.add("grant_type", "authorization_code");
        form.add("code_verifier", codeVerifier);
        return postToken(form);
    }

    public TokenResponse refreshAccessToken(String refreshToken) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("client_id", properties.requireClientId());
        addClientSecretIfPresent(form);
        form.add("refresh_token", refreshToken);
        form.add("grant_type", "refresh_token");
        return postToken(form);
    }

    private void addClientSecretIfPresent(LinkedMultiValueMap<String, String> form) {
        var secret = properties.optionalClientSecret();
        if (secret != null) {
            form.add("client_secret", secret);
        }
    }

    public @Nullable String fetchGoogleEmail(String accessToken) {
        try {
            var node = restClient
                    .get()
                    .uri("https://www.googleapis.com/oauth2/v2/userinfo")
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(MAP_TYPE);
            if (node == null) {
                return null;
            }
            var email = node.get("email");
            return email == null ? null : email.toString();
        } catch (RestClientException ex) {
            log.warn("Failed to fetch Google user email: {}", ex.getMessage());
            return null;
        }
    }

    public String createOrUpdateEvent(
            String accessToken,
            @Nullable String existingEventId,
            String title,
            LocalDate date,
            LocalTime start,
            LocalTime end,
            @Nullable String description) {
        var body = eventBody(title, date, start, end, description);
        if (existingEventId != null && !existingEventId.isBlank()) {
            try {
                var updated = restClient
                        .patch()
                        .uri(
                                "https://www.googleapis.com/calendar/v3/calendars/primary/events/{eventId}",
                                existingEventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(body)
                        .retrieve()
                        .body(MAP_TYPE);
                var id = stringField(updated, "id");
                if (id != null) {
                    return id;
                }
                return existingEventId;
            } catch (RestClientException ex) {
                log.warn(
                        "Google Calendar patch failed for event {}; creating new. reason={}",
                        existingEventId,
                        ex.getMessage());
            }
        }
        var created = restClient
                .post()
                .uri("https://www.googleapis.com/calendar/v3/calendars/primary/events")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(body)
                .retrieve()
                .body(MAP_TYPE);
        var id = stringField(created, "id");
        if (id == null) {
            throw new IllegalStateException("Google Calendar create returned no event id");
        }
        return id;
    }

    public void deleteEvent(String accessToken, String eventId) {
        try {
            restClient
                    .delete()
                    .uri("https://www.googleapis.com/calendar/v3/calendars/primary/events/{eventId}", eventId)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (org.springframework.web.client.RestClientResponseException ex) {
            var status = ex.getStatusCode().value();
            // Idempotent: already gone in Google Calendar.
            if (status == 404 || status == 410) {
                log.info("Google Calendar event {} already deleted (HTTP {})", eventId, status);
                return;
            }
            throw ex;
        }
    }

    private TokenResponse postToken(LinkedMultiValueMap<String, String> form) {
        final Map<String, Object> node;
        try {
            node = restClient
                    .post()
                    .uri("https://oauth2.googleapis.com/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(MAP_TYPE);
        } catch (org.springframework.web.client.RestClientResponseException ex) {
            var body = ex.getResponseBodyAsString();
            log.warn(
                    "Google token exchange HTTP {}: {}",
                    ex.getStatusCode().value(),
                    body == null || body.isBlank() ? ex.getMessage() : truncate(body, 400));
            throw new IllegalStateException(
                    "Google token exchange failed (HTTP " + ex.getStatusCode().value() + ")");
        } catch (RestClientException ex) {
            log.warn("Google token exchange transport error: {}", ex.getMessage());
            throw new IllegalStateException("Google token exchange failed: " + ex.getMessage());
        }
        var accessToken = stringField(node, "access_token");
        if (accessToken == null) {
            throw new IllegalStateException("Google token exchange failed: missing access_token");
        }
        var refreshToken = stringField(node, "refresh_token");
        long expiresIn = 3600L;
        if (node.get("expires_in") instanceof Number number) {
            expiresIn = number.longValue();
        }
        return new TokenResponse(accessToken, refreshToken, Instant.now().plusSeconds(expiresIn));
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max) + "…";
    }

    private static Map<String, Object> eventBody(
            String title, LocalDate date, LocalTime start, LocalTime end, @Nullable String description) {
        var startZdt = date.atTime(start).atZone(BUSINESS_ZONE);
        var endZdt = date.atTime(end).atZone(BUSINESS_ZONE);
        var body = new LinkedHashMap<String, Object>();
        body.put("summary", title);
        if (description != null && !description.isBlank()) {
            body.put("description", description);
        }
        body.put("start", Map.of("dateTime", OFFSET_FORMATTER.format(startZdt), "timeZone", BUSINESS_ZONE.getId()));
        body.put("end", Map.of("dateTime", OFFSET_FORMATTER.format(endZdt), "timeZone", BUSINESS_ZONE.getId()));
        body.put("visibility", "private");
        return body;
    }

    private static @Nullable String stringField(@Nullable Map<String, Object> node, String key) {
        if (node == null) {
            return null;
        }
        var value = node.get(key);
        return value == null ? null : value.toString();
    }

    public record TokenResponse(
            String accessToken, @Nullable String refreshToken, Instant expiresAt) {}
}

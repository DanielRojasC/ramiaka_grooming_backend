package com.ramiaka.grooming.integration.service.impl;

import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.integration.config.GoogleCalendarProperties;
import com.ramiaka.grooming.integration.controller.dto.GoogleCalendarStatusResponse;
import com.ramiaka.grooming.integration.controller.dto.GoogleOAuthCallbackRequest;
import com.ramiaka.grooming.integration.controller.dto.GoogleOAuthStartRequest;
import com.ramiaka.grooming.integration.controller.dto.GoogleOAuthStartResponse;
import com.ramiaka.grooming.integration.exception.enums.IntegrationError;
import com.ramiaka.grooming.integration.model.GoogleCalendarCredential;
import com.ramiaka.grooming.integration.repository.GoogleCalendarCredentialRepository;
import com.ramiaka.grooming.integration.service.GoogleCalendarIntegrationService;
import com.ramiaka.grooming.integration.service.support.GoogleCalendarClient;
import com.ramiaka.grooming.integration.service.support.GoogleOAuthStateStore;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

@Service
@Transactional(readOnly = true)
public class GoogleCalendarIntegrationServiceImpl implements GoogleCalendarIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(GoogleCalendarIntegrationServiceImpl.class);
    private static final String ENTITY = "GoogleCalendarCredential";

    private final GoogleCalendarProperties properties;
    private final GoogleCalendarCredentialRepository credentials;
    private final GoogleOAuthStateStore stateStore;
    private final GoogleCalendarClient googleClient;
    private final AuditRecorder audit;

    public GoogleCalendarIntegrationServiceImpl(
            GoogleCalendarProperties properties,
            GoogleCalendarCredentialRepository credentials,
            GoogleOAuthStateStore stateStore,
            GoogleCalendarClient googleClient,
            AuditRecorder audit) {
        this.properties = properties;
        this.credentials = credentials;
        this.stateStore = stateStore;
        this.googleClient = googleClient;
        this.audit = audit;
    }

    @Override
    public GoogleCalendarStatusResponse status(long userId) {
        return credentials
                .findById(userId)
                .map(GoogleCalendarStatusResponse::from)
                .orElseGet(GoogleCalendarStatusResponse::disconnected);
    }

    @Override
    public GoogleOAuthStartResponse startOAuth(long userId, GoogleOAuthStartRequest request) {
        requireConfigured();
        if (!"S256".equals(request.codeChallengeMethod())) {
            throw new InvalidRequestException("codeChallengeMethod", "INVALID_VALUE", "Solo se admite S256.");
        }
        if (!properties.matchesRedirectUri(request.redirectUri())) {
            throw new InvalidRequestException(
                    "redirectUri", "INVALID_VALUE", "La URI de redirección no está permitida.");
        }
        var state = stateStore.issue(
                userId, request.codeChallenge(), request.redirectUri().trim());
        var url = UriComponentsBuilder.fromUriString("https://accounts.google.com/o/oauth2/v2/auth")
                .queryParam("client_id", properties.requireClientId())
                .queryParam("redirect_uri", request.redirectUri().trim())
                .queryParam("response_type", "code")
                .queryParam("scope", "https://www.googleapis.com/auth/calendar.events")
                .queryParam("access_type", "offline")
                .queryParam("prompt", "consent")
                .queryParam("state", state)
                .queryParam("code_challenge", request.codeChallenge())
                .queryParam("code_challenge_method", "S256")
                .build(true)
                .toUriString();
        return new GoogleOAuthStartResponse(url, state);
    }

    @Override
    @Transactional
    public GoogleCalendarStatusResponse completeOAuth(long userId, GoogleOAuthCallbackRequest request) {
        requireConfigured();
        var entry = stateStore
                .consume(request.state(), userId)
                .orElseThrow(() -> BusinessRuleException.withDetail(
                        IntegrationError.GOOGLE_OAUTH_FAILED,
                        "La sesión de autorización expiró o no es válida. Vuelve a conectar."));
        if (!entry.redirectUri().equals(request.redirectUri().trim())) {
            throw BusinessRuleException.withDetail(
                    IntegrationError.GOOGLE_OAUTH_FAILED,
                    "La URI de redirección no coincide con la del inicio de OAuth.");
        }
        if (!pkceMatches(request.codeVerifier(), entry.codeChallenge())) {
            throw BusinessRuleException.withDetail(
                    IntegrationError.GOOGLE_OAUTH_FAILED,
                    "Falló la verificación PKCE. Vuelve a conectar Google Calendar.");
        }
        try {
            var tokens = googleClient.exchangeAuthorizationCode(
                    request.code(),
                    request.codeVerifier(),
                    request.redirectUri().trim());
            final String refreshToken;
            var tokenRefresh = tokens.refreshToken();
            if (tokenRefresh == null || tokenRefresh.isBlank()) {
                var existing = credentials.findById(userId).orElse(null);
                if (existing == null) {
                    log.warn("Google OAuth completed without refresh_token for userId={}", userId);
                    throw BusinessRuleException.withDetail(
                            IntegrationError.GOOGLE_OAUTH_FAILED,
                            "Google no devolvió un refresh token. Revoca el acceso en tu cuenta"
                                    + " de Google e inténtalo de nuevo.");
                }
                refreshToken = existing.getRefreshToken();
            } else {
                refreshToken = tokenRefresh;
            }
            var email = googleClient.fetchGoogleEmail(tokens.accessToken());
            var credential = credentials
                    .findById(userId)
                    .orElseGet(() -> GoogleCalendarCredential.connect(
                            userId, refreshToken, tokens.accessToken(), tokens.expiresAt(), email));
            credential.refreshTokens(refreshToken, tokens.accessToken(), tokens.expiresAt(), email);
            var saved = credentials.save(credential);
            audit.record(AuditAction.GOOGLE_CALENDAR_CONNECTED, ENTITY, userId, Map.of());
            return GoogleCalendarStatusResponse.from(saved);
        } catch (BusinessRuleException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.warn(
                    "Google OAuth callback failed for userId={}: {}: {}",
                    userId,
                    ex.getClass().getSimpleName(),
                    ex.getMessage());
            throw BusinessRuleException.withDetail(IntegrationError.GOOGLE_OAUTH_FAILED, oauthFailureDetail(ex));
        }
    }

    private static String oauthFailureDetail(RuntimeException ex) {
        var message = ex.getMessage();
        if (message != null && message.contains("token exchange")) {
            return "Google rechazó el intercambio del código. Comprueba el Client ID iOS,"
                    + " la URI de redirección y vuelve a conectar.";
        }
        return "No se pudo conectar Google Calendar. Inténtalo de nuevo.";
    }

    @Override
    @Transactional
    public void disconnect(long userId) {
        if (credentials.existsById(userId)) {
            credentials.deleteById(userId);
            audit.record(AuditAction.GOOGLE_CALENDAR_DISCONNECTED, ENTITY, userId, Map.of());
        }
    }

    private void requireConfigured() {
        if (!properties.isConfigured()) {
            throw new BusinessRuleException(IntegrationError.GOOGLE_CALENDAR_NOT_CONFIGURED);
        }
    }

    private static boolean pkceMatches(String codeVerifier, String codeChallenge) {
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(codeVerifier.getBytes(StandardCharsets.US_ASCII));
            var computed = Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
            return MessageDigest.isEqual(
                    computed.getBytes(StandardCharsets.US_ASCII), codeChallenge.getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}

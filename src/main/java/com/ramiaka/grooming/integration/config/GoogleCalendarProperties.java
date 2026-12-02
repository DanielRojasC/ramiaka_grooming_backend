package com.ramiaka.grooming.integration.config;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("ramiaka.google")
public record GoogleCalendarProperties(
        @Nullable String clientId,
        @Nullable String clientSecret,
        @Nullable String oauthRedirectUri) {

    public boolean isConfigured() {
        // clientSecret is optional: iOS OAuth clients have none; Desktop/Web provide one.
        return notBlank(clientId) && notBlank(oauthRedirectUri);
    }

    public String requireClientId() {
        return require(clientId, "clientId");
    }

    public boolean hasClientSecret() {
        return notBlank(clientSecret);
    }

    public String requireClientSecret() {
        return require(clientSecret, "clientSecret");
    }

    /** Blank when using a public OAuth client (e.g. iOS) that has no secret. */
    public @Nullable String optionalClientSecret() {
        return hasClientSecret() ? clientSecret.trim() : null;
    }

    public String requireRedirectUri() {
        return require(oauthRedirectUri, "oauthRedirectUri");
    }

    public boolean matchesRedirectUri(String redirectUri) {
        return requireRedirectUri().equals(redirectUri.trim());
    }

    private static boolean notBlank(@Nullable String value) {
        return value != null && !value.isBlank();
    }

    private static String require(@Nullable String value, String name) {
        if (!notBlank(value)) {
            throw new IllegalStateException("ramiaka.google." + name + " is not configured");
        }
        return value.trim();
    }
}

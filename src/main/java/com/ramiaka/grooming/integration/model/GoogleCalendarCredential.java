package com.ramiaka.grooming.integration.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Persistable;

@Entity
@Table(schema = "users", name = "google_calendar_credential")
public class GoogleCalendarCredential implements Persistable<Long> {

    @Id
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "refresh_token", nullable = false, columnDefinition = "text")
    private String refreshToken = "";

    @Column(name = "access_token", columnDefinition = "text")
    private @Nullable String accessToken;

    @Column(name = "access_token_expires_at")
    private @Nullable Instant accessTokenExpiresAt;

    @Column(name = "google_email", length = 320)
    private @Nullable String googleEmail;

    @Column(name = "connected_at", nullable = false)
    private @Nullable Instant connectedAt;

    @Column(name = "updated_at", nullable = false)
    private @Nullable Instant updatedAt;

    /**
     * Assigned {@code user_id} is never null, so Spring Data would otherwise treat every
     * instance as existing and call {@code merge()}. Track newness explicitly.
     */
    @Transient
    private boolean newCredential = true;

    protected GoogleCalendarCredential() {}

    public static GoogleCalendarCredential connect(
            long userId,
            String refreshToken,
            @Nullable String accessToken,
            @Nullable Instant accessTokenExpiresAt,
            @Nullable String googleEmail) {
        var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        var entity = new GoogleCalendarCredential();
        entity.userId = userId;
        entity.refreshToken = refreshToken;
        entity.accessToken = accessToken;
        entity.accessTokenExpiresAt = accessTokenExpiresAt;
        entity.googleEmail = googleEmail;
        entity.connectedAt = now;
        entity.updatedAt = now;
        entity.newCredential = true;
        return entity;
    }

    public void refreshTokens(
            String refreshToken,
            @Nullable String accessToken,
            @Nullable Instant accessTokenExpiresAt,
            @Nullable String googleEmail) {
        this.refreshToken = refreshToken;
        this.accessToken = accessToken;
        this.accessTokenExpiresAt = accessTokenExpiresAt;
        if (googleEmail != null && !googleEmail.isBlank()) {
            this.googleEmail = googleEmail;
        }
    }

    public void updateAccessToken(String accessToken, Instant expiresAt) {
        this.accessToken = accessToken;
        this.accessTokenExpiresAt = expiresAt;
    }

    @Override
    public Long getId() {
        return userId;
    }

    @Override
    public boolean isNew() {
        return newCredential;
    }

    @PostLoad
    @PostPersist
    void markStored() {
        newCredential = false;
    }

    @PrePersist
    void onPersist() {
        var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        if (connectedAt == null) {
            connectedAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public Long getUserId() {
        return userId;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public @Nullable String getAccessToken() {
        return accessToken;
    }

    public @Nullable Instant getAccessTokenExpiresAt() {
        return accessTokenExpiresAt;
    }

    public @Nullable String getGoogleEmail() {
        return googleEmail;
    }

    public Instant getConnectedAt() {
        return Objects.requireNonNull(connectedAt, "not persisted");
    }
}

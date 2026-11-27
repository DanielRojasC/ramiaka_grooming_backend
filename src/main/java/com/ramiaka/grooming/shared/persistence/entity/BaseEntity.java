package com.ramiaka.grooming.shared.persistence.entity;

import com.ramiaka.grooming.shared.error.enums.CommonError;
import com.ramiaka.grooming.shared.error.exception.ConflictException;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import org.hibernate.Hibernate;
import org.jspecify.annotations.Nullable;

/**
 * Legacy-compatible base for tables that expose {@code id} (bigint identity),
 * {@code created_at} and {@code updated_at} only (ADR 0004 — no {@code version}/audit-by).
 */
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private @Nullable Long id;

    @Column(name = "created_at", nullable = false, updatable = false)
    private @Nullable Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private @Nullable Instant updatedAt;

    /** PostgreSQL stores microseconds; truncating here keeps the in-memory value equal to the persisted one. */
    @PrePersist
    void onPersist() {
        var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    /**
     * Opaque optimistic-concurrency token for tables without a {@code version} column (ADR 0004): the ISO-8601
     * {@code updatedAt} truncated to microseconds. It only changes when the row is actually written.
     */
    public String versionToken() {
        return getUpdatedAt().truncatedTo(ChronoUnit.MICROS).toString();
    }

    /** @throws ConflictException {@code CONCURRENT_MODIFICATION} when {@code expected} is not the current version */
    public void verifyVersion(Instant expected) {
        if (!getUpdatedAt().truncatedTo(ChronoUnit.MICROS).equals(expected)) {
            throw new ConflictException(CommonError.CONCURRENT_MODIFICATION);
        }
    }

    public Long getId() {
        return Objects.requireNonNull(id, "Entity not persisted yet");
    }

    public Instant getCreatedAt() {
        return Objects.requireNonNull(createdAt, "Entity not persisted yet");
    }

    public Instant getUpdatedAt() {
        return Objects.requireNonNull(updatedAt, "Entity not persisted yet");
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BaseEntity that) || Hibernate.getClass(this) != Hibernate.getClass(that)) {
            return false;
        }
        return id != null && id.equals(that.id);
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}

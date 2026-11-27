package com.ramiaka.grooming.auth.service.support;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Single-node refresh rotation / reuse detection without a {@code refresh_tokens} table (ADR 0004).
 *
 * <p>Tracks issued refresh JTIs and families in memory. Reuse of a rotated jti revokes the whole
 * family. Entries expire lazily when their JWT {@code exp} has passed.
 */
@Component
public class RefreshTokenStore {

    private final ConcurrentHashMap<String, RefreshEntry> byJti = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Instant> revokedFamilies = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Set<String>> familiesByUser = new ConcurrentHashMap<>();

    public String newFamilyId() {
        return UUID.randomUUID().toString();
    }

    public void register(String jti, Long userId, String familyId, Instant expiresAt) {
        purgeExpired(Instant.now());
        byJti.put(jti, new RefreshEntry(userId, familyId, expiresAt, false));
        familiesByUser
                .computeIfAbsent(userId, id -> ConcurrentHashMap.newKeySet())
                .add(familyId);
    }

    /**
     * Marks {@code jti} as used. Returns {@code false} if the token is unknown, expired, already
     * used, or belongs to a revoked family (caller should treat as reuse / revoke).
     */
    public ConsumeResult consume(String jti, Instant now) {
        purgeExpired(now);
        var entry = byJti.get(jti);
        if (entry == null) {
            return ConsumeResult.unknown();
        }
        if (!entry.expiresAt.isAfter(now)) {
            byJti.remove(jti, entry);
            return ConsumeResult.unknown();
        }
        if (isFamilyRevoked(entry.familyId, now)) {
            return ConsumeResult.revoked(entry.userId, entry.familyId);
        }
        if (entry.used) {
            revokeFamily(entry.familyId, now);
            return ConsumeResult.reuse(entry.userId, entry.familyId);
        }
        var updated = new RefreshEntry(entry.userId, entry.familyId, entry.expiresAt, true);
        if (!byJti.replace(jti, entry, updated)) {
            // Concurrent consume of the same jti → treat as reuse.
            var latest = byJti.get(jti);
            if (latest != null) {
                revokeFamily(latest.familyId, now);
                return ConsumeResult.reuse(latest.userId, latest.familyId);
            }
            return ConsumeResult.unknown();
        }
        return ConsumeResult.ok(entry.userId, entry.familyId);
    }

    public void revokeFamily(String familyId, Instant now) {
        revokedFamilies.put(familyId, now);
        byJti.entrySet().removeIf(e -> e.getValue().familyId.equals(familyId));
    }

    public void revokeAllForUser(Long userId, Instant now) {
        var families = familiesByUser.remove(userId);
        if (families == null) {
            return;
        }
        for (var familyId : families) {
            revokeFamily(familyId, now);
        }
    }

    public void revokeByJti(String jti, Instant now) {
        var entry = byJti.get(jti);
        if (entry != null) {
            revokeFamily(entry.familyId, now);
        } else {
            // Still blacklist the jti so a later present of an untracked token fails closed if we
            // re-register — for logout of an unknown jti we mark a synthetic family revoke via
            // a tombstone entry consumed path. Store a used tombstone.
            byJti.put(jti, new RefreshEntry(-1L, "tombstone-" + jti, now.plusSeconds(86_400), true));
        }
    }

    public boolean isFamilyRevoked(String familyId, Instant now) {
        var revokedAt = revokedFamilies.get(familyId);
        return revokedAt != null;
    }

    private void purgeExpired(Instant now) {
        byJti.entrySet().removeIf(e -> !e.getValue().expiresAt.isAfter(now));
        revokedFamilies.entrySet().removeIf(e -> e.getValue().isBefore(now.minusSeconds(86_400L * 31)));
    }

    public record ConsumeResult(Status status, Long userId, String familyId) {
        public enum Status {
            OK,
            UNKNOWN,
            REUSE,
            REVOKED
        }

        static ConsumeResult ok(Long userId, String familyId) {
            return new ConsumeResult(Status.OK, userId, familyId);
        }

        static ConsumeResult unknown() {
            return new ConsumeResult(Status.UNKNOWN, null, null);
        }

        static ConsumeResult reuse(Long userId, String familyId) {
            return new ConsumeResult(Status.REUSE, userId, familyId);
        }

        static ConsumeResult revoked(Long userId, String familyId) {
            return new ConsumeResult(Status.REVOKED, userId, familyId);
        }

        public boolean isSuccess() {
            return status == Status.OK;
        }
    }

    private record RefreshEntry(Long userId, String familyId, Instant expiresAt, boolean used) {}
}

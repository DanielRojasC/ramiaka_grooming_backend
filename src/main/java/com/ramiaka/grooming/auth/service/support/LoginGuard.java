package com.ramiaka.grooming.auth.service.support;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * In-memory failed-login / lockout tracking (no lockout columns on {@code users.user}, ADR 0004).
 * Single-node only.
 */
@Component
public class LoginGuard {

    private final ConcurrentHashMap<String, AttemptState> attempts = new ConcurrentHashMap<>();

    public boolean isLocked(String normalizedEmail, Instant now) {
        var state = attempts.get(normalizedEmail);
        return state != null && state.lockedUntil != null && state.lockedUntil.isAfter(now);
    }

    public void registerFailure(String normalizedEmail, Instant now, int maxFailedAttempts, Duration lockoutDuration) {
        attempts.compute(normalizedEmail, (email, existing) -> {
            var state = existing == null ? new AttemptState() : existing;
            if (state.lockedUntil != null && state.lockedUntil.isAfter(now)) {
                return state;
            }
            if (state.lockedUntil != null && !state.lockedUntil.isAfter(now)) {
                state.lockedUntil = null;
                state.failedAttempts = 0;
            }
            state.failedAttempts += 1;
            if (state.failedAttempts >= maxFailedAttempts) {
                state.lockedUntil = now.plus(lockoutDuration);
                state.failedAttempts = 0;
            }
            return state;
        });
    }

    public boolean justLocked(String normalizedEmail, Instant now) {
        var state = attempts.get(normalizedEmail);
        return state != null && state.lockedUntil != null && !state.lockedUntil.isBefore(now);
    }

    public void registerSuccess(String normalizedEmail) {
        attempts.remove(normalizedEmail);
    }

    private static final class AttemptState {
        private int failedAttempts;
        private Instant lockedUntil;
    }
}

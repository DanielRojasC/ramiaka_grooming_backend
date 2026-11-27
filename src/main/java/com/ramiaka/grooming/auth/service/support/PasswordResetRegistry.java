package com.ramiaka.grooming.auth.service.support;

import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Tracks the latest password-reset JWT {@code jti} per user (in-memory, ADR 0004). A new forgot
 * replaces the previous jti so older reset tokens become invalid.
 */
@Component
public class PasswordResetRegistry {

    private final ConcurrentHashMap<Long, String> activeJtiByUser = new ConcurrentHashMap<>();

    public void activate(Long userId, String jti) {
        activeJtiByUser.put(userId, jti);
    }

    public boolean isActive(Long userId, String jti) {
        return jti != null && jti.equals(activeJtiByUser.get(userId));
    }

    public void clear(Long userId, String jti) {
        activeJtiByUser.remove(userId, jti);
    }
}

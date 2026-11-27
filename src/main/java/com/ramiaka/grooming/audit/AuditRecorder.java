package com.ramiaka.grooming.audit;

import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Public API of the audit module. Callers in other modules must use this interface only.
 * Persistence is logging-only until an audit table exists in the legacy BD (ADR 0004).
 */
public interface AuditRecorder {

    void record(
            AuditAction action,
            String entityType,
            @Nullable Long entityId,
            @Nullable Object before,
            @Nullable Object after);

    void record(AuditAction action, String entityType, @Nullable Long entityId, Map<String, Object> metadata);

    /**
     * Records security-failure events so they survive the outer rollback (login failed, lockout,
     * refresh reuse).
     */
    void recordSecurityEvent(
            AuditAction action, String entityType, @Nullable Long entityId, Map<String, Object> metadata);
}

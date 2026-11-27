package com.ramiaka.grooming.audit;

import com.ramiaka.grooming.shared.security.CurrentUser;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

/**
 * Append-only audit via structured logs until a dedicated table exists in the legacy BD (ADR 0004).
 */
@Service
public class LoggingAuditRecorder implements AuditRecorder {

    private static final Logger log = LoggerFactory.getLogger(LoggingAuditRecorder.class);

    private final CurrentUser currentUser;
    private final Clock clock;

    public LoggingAuditRecorder(CurrentUser currentUser, Clock clock) {
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @Override
    public void record(
            AuditAction action,
            String entityType,
            @Nullable Long entityId,
            @Nullable Object before,
            @Nullable Object after) {
        emit(action, entityType, entityId, asMap(before), asMap(after), Map.of());
    }

    @Override
    public void record(AuditAction action, String entityType, @Nullable Long entityId, Map<String, Object> metadata) {
        emit(action, entityType, entityId, null, null, metadata);
    }

    @Override
    public void recordSecurityEvent(
            AuditAction action, String entityType, @Nullable Long entityId, Map<String, Object> metadata) {
        emit(action, entityType, entityId, null, null, metadata);
    }

    private void emit(
            AuditAction action,
            String entityType,
            @Nullable Long entityId,
            @Nullable Map<String, Object> before,
            @Nullable Map<String, Object> after,
            Map<String, Object> metadata) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("at", clock.instant().toString());
        payload.put("action", action.name());
        payload.put("entityType", entityType);
        if (entityId != null) {
            payload.put("entityId", entityId);
        }
        currentUser.findId().ifPresent(id -> payload.put("actorId", id));
        var traceId = MDC.get("traceId");
        if (traceId != null) {
            payload.put("traceId", traceId);
        }
        if (before != null && !before.isEmpty()) {
            payload.put("before", before);
        }
        if (after != null && !after.isEmpty()) {
            payload.put("after", after);
        }
        if (metadata != null && !metadata.isEmpty()) {
            payload.put("metadata", metadata);
        }
        log.info("audit event={}", payload);
    }

    @SuppressWarnings("unchecked")
    private static @Nullable Map<String, Object> asMap(@Nullable Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Map<?, ?> map) {
            var copy = new LinkedHashMap<String, Object>();
            map.forEach((k, v) -> copy.put(String.valueOf(k), v));
            return copy;
        }
        return Map.of("value", String.valueOf(value));
    }
}

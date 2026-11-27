package com.ramiaka.grooming.shared.idempotency;

import com.ramiaka.grooming.shared.error.enums.CommonError;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.security.CurrentUser;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * Single-node idempotency store (no {@code idempotency_records} table in legacy BD — ADR 0004).
 * Keys are scoped by authenticated user and expire lazily after ~24h.
 */
@Service
public class IdempotencyService {

    private static final Duration TTL = Duration.ofHours(24);

    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();
    private final CurrentUser currentUser;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public IdempotencyService(CurrentUser currentUser, JsonMapper jsonMapper, Clock clock) {
        this.currentUser = currentUser;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    @SuppressWarnings("unchecked")
    public <T> T execute(String scope, UUID key, Object request, Supplier<T> creation) {
        var now = clock.instant();
        purgeExpired(now);
        var storeKey = currentUser.id() + ":" + scope + ":" + key;
        var hash = hash(request);
        var existing = entries.get(storeKey);
        if (existing != null && existing.expiresAt().isAfter(now)) {
            if (!existing.requestHash().equals(hash)) {
                throw new BusinessRuleException(CommonError.IDEMPOTENCY_KEY_REUSED);
            }
            return (T) existing.response();
        }
        var result = creation.get();
        entries.put(storeKey, new Entry(hash, result, now.plus(TTL)));
        return result;
    }

    private String hash(Object request) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            var bytes = jsonMapper.writeValueAsBytes(request);
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }

    private void purgeExpired(Instant now) {
        entries.entrySet().removeIf(e -> !e.getValue().expiresAt().isAfter(now));
    }

    private record Entry(String requestHash, Object response, Instant expiresAt) {}
}

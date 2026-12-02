package com.ramiaka.grooming.integration.service.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class GoogleOAuthStateStore {

    private static final Duration TTL = Duration.ofMinutes(10);

    private final Clock clock;
    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    public GoogleOAuthStateStore(Clock clock) {
        this.clock = clock;
    }

    public String issue(long userId, String codeChallenge, String redirectUri) {
        purgeExpired();
        var state = UUID.randomUUID().toString().replace("-", "");
        entries.put(
                state,
                new Entry(userId, codeChallenge, redirectUri, clock.instant().plus(TTL)));
        return state;
    }

    public Optional<Entry> consume(String state, long userId) {
        purgeExpired();
        var entry = entries.remove(state);
        if (entry == null || entry.userId() != userId || entry.expiresAt().isBefore(clock.instant())) {
            return Optional.empty();
        }
        return Optional.of(entry);
    }

    private void purgeExpired() {
        var now = clock.instant();
        entries.entrySet().removeIf(e -> e.getValue().expiresAt().isBefore(now));
    }

    public record Entry(long userId, String codeChallenge, String redirectUri, Instant expiresAt) {}
}

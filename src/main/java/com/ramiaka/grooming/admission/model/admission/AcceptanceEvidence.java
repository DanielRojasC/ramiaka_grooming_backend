package com.ramiaka.grooming.admission.model.admission;

import com.ramiaka.grooming.admission.model.admission.enums.AcceptanceRelationship;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * MVP textual evidence stored in {@code owner_signature_url}: {@code CHECKBOX|{name}|{relationship}}.
 */
public final class AcceptanceEvidence {

    private static final String PREFIX = "CHECKBOX|";

    private AcceptanceEvidence() {}

    public static String encode(String acceptedByName, AcceptanceRelationship relationship) {
        return PREFIX + acceptedByName.strip() + "|" + relationship.name();
    }

    public static Optional<Parsed> parse(@Nullable String raw) {
        if (raw == null || !raw.startsWith(PREFIX)) {
            return Optional.empty();
        }
        var payload = raw.substring(PREFIX.length());
        var sep = payload.lastIndexOf('|');
        if (sep <= 0 || sep >= payload.length() - 1) {
            return Optional.empty();
        }
        var name = payload.substring(0, sep).strip();
        if (name.isEmpty()) {
            return Optional.empty();
        }
        try {
            var relationship =
                    AcceptanceRelationship.valueOf(payload.substring(sep + 1).strip());
            return Optional.of(new Parsed(name, relationship));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public record Parsed(String acceptedByName, AcceptanceRelationship relationship) {}
}

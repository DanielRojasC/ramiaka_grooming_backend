package com.ramiaka.grooming.shared.web;

import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
import org.jspecify.annotations.Nullable;

/** Validates and normalizes the free-text {@code q} parameter (contract §4). */
public final class SearchTerm {

    public static final String PARAMETER = "q";
    public static final int MIN_LENGTH = 2;
    public static final int MAX_LENGTH = 100;

    private SearchTerm() {}

    /**
     * @return the trimmed term, or {@code null} when {@code raw} is absent, empty or only whitespace
     * @throws InvalidRequestException when the trimmed term has fewer than 2 or more than 100 characters
     */
    public static @Nullable String parse(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        var term = raw.strip();
        if (term.isEmpty()) {
            return null;
        }
        if (term.length() < MIN_LENGTH || term.length() > MAX_LENGTH) {
            throw new InvalidRequestException(
                    PARAMETER,
                    "INVALID_LENGTH",
                    "La búsqueda debe tener entre %d y %d caracteres.".formatted(MIN_LENGTH, MAX_LENGTH));
        }
        return term;
    }
}

package com.ramiaka.grooming.shared.web;

import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
import java.time.Instant;
import java.time.format.DateTimeParseException;

/** Parses the opaque {@code version} string (ISO-8601 instant) sent by clients. */
public final class VersionParam {

    private static final String FIELD = "version";

    private VersionParam() {}

    /** @throws InvalidRequestException 400 with {@code errors[0].field = "version"} when blank or not an ISO-8601 instant */
    public static Instant parse(String version) {
        try {
            return Instant.parse(version.strip());
        } catch (DateTimeParseException e) {
            throw new InvalidRequestException(FIELD, "INVALID_FORMAT", "La versión no es válida.");
        }
    }
}

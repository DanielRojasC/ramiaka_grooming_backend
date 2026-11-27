package com.ramiaka.grooming.shared.error;

import java.net.URI;
import java.util.Locale;
import java.util.Objects;
import org.slf4j.MDC;
import org.springframework.http.ProblemDetail;

public final class Problems {

    private static final String TYPE_BASE = "https://ramiaka.app/problems/";

    private Problems() {}

    public static ProblemDetail of(ErrorCode code) {
        return of(code, code.message());
    }

    public static ProblemDetail of(ErrorCode code, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(code.status(), detail);
        problem.setType(
                URI.create(TYPE_BASE + code.name().toLowerCase(Locale.ROOT).replace('_', '-')));
        problem.setTitle(code.status().getReasonPhrase());
        problem.setProperty("code", code.name());
        problem.setProperty("traceId", Objects.requireNonNullElse(MDC.get("traceId"), "n/a"));
        return problem;
    }
}

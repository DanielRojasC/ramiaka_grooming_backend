package com.ramiaka.grooming.shared.error;

import org.springframework.http.HttpStatus;

public interface ErrorCode {

    String name();

    HttpStatus status();

    /** User-facing Spanish message; may contain {@link String#formatted} placeholders. */
    String message();
}

package com.ramiaka.grooming.shared.error.exception;

import com.ramiaka.grooming.shared.error.FieldErrorResponse;
import com.ramiaka.grooming.shared.error.enums.CommonError;
import java.util.List;

/** Request input that is syntactically valid HTTP but breaks a documented parameter rule (400 with {@code errors[]}). */
public final class InvalidRequestException extends ApiException {

    private final List<FieldErrorResponse> errors;

    public InvalidRequestException(List<FieldErrorResponse> errors) {
        super(CommonError.VALIDATION_FAILED);
        this.errors = List.copyOf(errors);
    }

    public InvalidRequestException(String field, String code, String message) {
        this(List.of(new FieldErrorResponse(field, code, message)));
    }

    public List<FieldErrorResponse> errors() {
        return errors;
    }
}

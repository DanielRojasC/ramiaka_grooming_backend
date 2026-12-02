package com.ramiaka.grooming.shared.error.exception;

import com.ramiaka.grooming.shared.error.ErrorCode;

public abstract sealed class ApiException extends RuntimeException
        permits NotFoundException,
                ConflictException,
                BusinessRuleException,
                ForbiddenOperationException,
                InvalidRequestException {

    private final ErrorCode errorCode;

    protected ApiException(ErrorCode errorCode, Object... args) {
        super(args.length == 0 ? errorCode.message() : errorCode.message().formatted(args));
        this.errorCode = errorCode;
    }

    /**
     * Keeps {@code errorCode} for Problem Details {@code code}/status while using a contextual
     * detail (e.g. ACCEPTED void blocked).
     */
    protected ApiException(ErrorCode errorCode, String detail) {
        super(detail);
        this.errorCode = errorCode;
    }

    public ErrorCode errorCode() {
        return errorCode;
    }
}

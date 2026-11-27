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
        super(errorCode.message().formatted(args));
        this.errorCode = errorCode;
    }

    public ErrorCode errorCode() {
        return errorCode;
    }
}

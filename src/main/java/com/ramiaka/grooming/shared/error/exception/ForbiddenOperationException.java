package com.ramiaka.grooming.shared.error.exception;

import com.ramiaka.grooming.shared.error.ErrorCode;

public final class ForbiddenOperationException extends ApiException {

    public ForbiddenOperationException(ErrorCode errorCode, Object... args) {
        super(errorCode, args);
    }
}

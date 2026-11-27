package com.ramiaka.grooming.shared.error.exception;

import com.ramiaka.grooming.shared.error.ErrorCode;

public final class NotFoundException extends ApiException {

    public NotFoundException(ErrorCode errorCode, Object... args) {
        super(errorCode, args);
    }
}

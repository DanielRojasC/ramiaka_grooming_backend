package com.ramiaka.grooming.shared.error.exception;

import com.ramiaka.grooming.shared.error.ErrorCode;

public non-sealed class BusinessRuleException extends ApiException {

    public BusinessRuleException(ErrorCode errorCode, Object... args) {
        super(errorCode, args);
    }
}

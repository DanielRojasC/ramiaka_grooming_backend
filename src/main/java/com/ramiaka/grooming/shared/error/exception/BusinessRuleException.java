package com.ramiaka.grooming.shared.error.exception;

import com.ramiaka.grooming.shared.error.ErrorCode;

public non-sealed class BusinessRuleException extends ApiException {

    public BusinessRuleException(ErrorCode errorCode, Object... args) {
        super(errorCode, args);
    }

    /** Same error {@code code}, contextual Spanish detail for the client. */
    public static BusinessRuleException withDetail(ErrorCode errorCode, String detail) {
        return new BusinessRuleException(errorCode, detail, true);
    }

    private BusinessRuleException(ErrorCode errorCode, String detail, boolean ignored) {
        super(errorCode, detail);
        // {@code ignored} disambiguates from the varargs constructor when detail is a String.
    }
}

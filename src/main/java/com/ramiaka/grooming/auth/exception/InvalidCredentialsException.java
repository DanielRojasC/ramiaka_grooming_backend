package com.ramiaka.grooming.auth.exception;

import com.ramiaka.grooming.auth.exception.enums.AuthError;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;

public final class InvalidCredentialsException extends BusinessRuleException {

    public InvalidCredentialsException() {
        super(AuthError.INVALID_CREDENTIALS);
    }
}

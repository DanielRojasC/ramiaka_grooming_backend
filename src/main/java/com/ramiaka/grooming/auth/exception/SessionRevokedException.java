package com.ramiaka.grooming.auth.exception;

import com.ramiaka.grooming.auth.exception.enums.AuthError;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;

public final class SessionRevokedException extends BusinessRuleException {

    public SessionRevokedException() {
        super(AuthError.SESSION_REVOKED);
    }
}

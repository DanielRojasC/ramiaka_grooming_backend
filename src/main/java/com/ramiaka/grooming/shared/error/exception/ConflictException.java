package com.ramiaka.grooming.shared.error.exception;

import com.ramiaka.grooming.shared.error.ConflictItem;
import com.ramiaka.grooming.shared.error.ErrorCode;
import java.util.List;

public final class ConflictException extends ApiException {

    private final List<ConflictItem> conflicts;

    public ConflictException(ErrorCode errorCode, List<ConflictItem> conflicts) {
        super(errorCode);
        this.conflicts = List.copyOf(conflicts);
    }

    public ConflictException(ErrorCode errorCode) {
        this(errorCode, List.of());
    }

    public List<ConflictItem> conflicts() {
        return conflicts;
    }
}

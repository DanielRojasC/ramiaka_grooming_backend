package com.ramiaka.grooming.shared.error.mapper;

import com.ramiaka.grooming.shared.error.ErrorCode;
import com.ramiaka.grooming.shared.error.enums.CommonError;
import java.util.Locale;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/**
 * Maps database constraint names to domain {@link ErrorCode}s. Module-specific codes that live
 * outside {@code shared} are translated in the owning service (pre-check) because Modulith forbids
 * {@code shared → client}. Unique document races still surface as {@link CommonError#DATA_CONFLICT}
 * unless the service caught them first.
 */
@Component
public class ConstraintErrorMapper {

    public Optional<ErrorCode> resolve(DataIntegrityViolationException exception) {
        var message =
                String.valueOf(exception.getMostSpecificCause().getMessage()).toLowerCase(Locale.ROOT);
        if (message.contains("uq_client_document") || message.contains("client_document")) {
            // Prefer ClientService pre-check → CLIENT_DOCUMENT_EXISTS; race fallback.
            return Optional.of(CommonError.DATA_CONFLICT);
        }
        return Optional.of(CommonError.DATA_CONFLICT);
    }
}

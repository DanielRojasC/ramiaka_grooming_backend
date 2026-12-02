package com.ramiaka.grooming.grooming;

import java.util.Collection;
import java.util.Map;

/** Public API of the grooming module for other modules (discharge). */
public interface GroomingApi {

    /**
     * Grooming session by id (any status).
     *
     * @throws com.ramiaka.grooming.shared.error.exception.NotFoundException {@code GROOMING_SESSION_NOT_FOUND}
     */
    GroomingSessionDischargeSnapshot requireSession(long sessionId);

    /**
     * Finished grooming session required to open a discharge.
     *
     * @throws com.ramiaka.grooming.shared.error.exception.NotFoundException {@code GROOMING_SESSION_NOT_FOUND}
     * @throws com.ramiaka.grooming.shared.error.exception.BusinessRuleException {@code SESSION_NOT_FINISHED}
     */
    GroomingSessionDischargeSnapshot requireFinishedForDischarge(long sessionId);

    /** Session id → admission id for the given sessions; missing ids are absent. */
    Map<Long, Long> admissionIdsBySessionIds(Collection<Long> sessionIds);
}

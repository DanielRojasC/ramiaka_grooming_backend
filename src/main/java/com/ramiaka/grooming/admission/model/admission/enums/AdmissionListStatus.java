package com.ramiaka.grooming.admission.model.admission.enums;

/** Query filter for {@code GET /admissions}; {@code ALL} means no status filter. */
public enum AdmissionListStatus {
    DRAFT,
    REGISTERED,
    ACCEPTED,
    /** DRAFT ∪ REGISTERED — admissions not yet accepted / service not started. */
    PENDING,
    ALL
}

package com.ramiaka.grooming.admission;

/** Public API of the admission module for other modules (discharge). */
public interface AdmissionApi {

    /**
     * Admission required to validate discharge rules (R5).
     *
     * @throws com.ramiaka.grooming.shared.error.exception.NotFoundException {@code ADMISSION_NOT_FOUND}
     */
    AdmissionDischargeContext requireForDischarge(long admissionId);
}

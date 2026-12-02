package com.ramiaka.grooming.admission.service;

import com.ramiaka.grooming.admission.AdmissionApi;
import com.ramiaka.grooming.admission.controller.dto.AcceptAdmissionRequest;
import com.ramiaka.grooming.admission.controller.dto.AdmissionDetailResponse;
import com.ramiaka.grooming.admission.controller.dto.AdmissionSummaryResponse;
import com.ramiaka.grooming.admission.controller.dto.AssessmentDetailResponse;
import com.ramiaka.grooming.admission.controller.dto.CreateAdmissionRequest;
import com.ramiaka.grooming.admission.controller.dto.RegisterAdmissionRequest;
import com.ramiaka.grooming.admission.controller.dto.UpdateAdmissionRequest;
import com.ramiaka.grooming.admission.controller.dto.UpdateAssessmentRequest;
import com.ramiaka.grooming.admission.controller.dto.VoidAdmissionRequest;
import com.ramiaka.grooming.admission.model.admission.enums.AdmissionListStatus;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AdmissionService extends AdmissionApi {

    AdmissionDetailResponse create(CreateAdmissionRequest request, UUID idempotencyKey);

    Page<AdmissionSummaryResponse> list(
            @Nullable String query, AdmissionListStatus status, @Nullable Long petId, Pageable pageable);

    AdmissionDetailResponse get(Long id);

    AdmissionDetailResponse update(Long id, UpdateAdmissionRequest request);

    AdmissionDetailResponse register(Long id, RegisterAdmissionRequest request, UUID idempotencyKey);

    AdmissionDetailResponse accept(Long id, AcceptAdmissionRequest request, UUID idempotencyKey);

    AdmissionDetailResponse voidAdmission(Long id, VoidAdmissionRequest request, UUID idempotencyKey);

    AssessmentDetailResponse getAssessment(Long id);

    AssessmentDetailResponse updateAssessment(Long id, UpdateAssessmentRequest request);
}

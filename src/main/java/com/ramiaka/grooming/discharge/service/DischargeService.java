package com.ramiaka.grooming.discharge.service;

import com.ramiaka.grooming.discharge.controller.dto.CreateDischargeRequest;
import com.ramiaka.grooming.discharge.controller.dto.DischargeDetailResponse;
import com.ramiaka.grooming.discharge.controller.dto.DischargeSummaryResponse;
import com.ramiaka.grooming.discharge.controller.dto.RegisterDischargeRequest;
import com.ramiaka.grooming.discharge.controller.dto.UpdateDischargeRequest;
import com.ramiaka.grooming.discharge.model.discharge.enums.DischargeListStatus;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DischargeService {

    DischargeDetailResponse create(CreateDischargeRequest request, UUID idempotencyKey);

    Page<DischargeSummaryResponse> list(
            DischargeListStatus status, @Nullable Long groomingSessionId, @Nullable Long petId, Pageable pageable);

    DischargeDetailResponse get(Long id);

    DischargeDetailResponse update(Long id, UpdateDischargeRequest request);

    DischargeDetailResponse register(Long id, RegisterDischargeRequest request, UUID idempotencyKey);
}

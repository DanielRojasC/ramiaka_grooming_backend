package com.ramiaka.grooming.grooming.service;

import com.ramiaka.grooming.grooming.GroomingApi;
import com.ramiaka.grooming.grooming.controller.dto.FinishGroomingSessionForm;
import com.ramiaka.grooming.grooming.controller.dto.GroomingSessionDetailResponse;
import com.ramiaka.grooming.grooming.controller.dto.GroomingSessionSummaryResponse;
import com.ramiaka.grooming.grooming.controller.dto.SessionChecklistItemResponse;
import com.ramiaka.grooming.grooming.controller.dto.UpdateChecklistItemRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface GroomingSessionService extends GroomingApi {

    Page<GroomingSessionSummaryResponse> list(boolean active, Pageable pageable);

    GroomingSessionDetailResponse get(Long id);

    SessionChecklistItemResponse updateChecklistItem(Long sessionId, Long itemId, UpdateChecklistItemRequest request);

    GroomingSessionDetailResponse finish(Long id, FinishGroomingSessionForm form, UUID idempotencyKey);
}

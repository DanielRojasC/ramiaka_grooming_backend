package com.ramiaka.grooming.client.service;

import com.ramiaka.grooming.client.ClientApi;
import com.ramiaka.grooming.client.controller.dto.ClientDetailResponse;
import com.ramiaka.grooming.client.controller.dto.ClientSummaryResponse;
import com.ramiaka.grooming.client.controller.dto.UpdateClientRequest;
import com.ramiaka.grooming.shared.web.ListStatus;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ClientService extends ClientApi {

    /**
     * @param query raw {@code q} parameter; blank means no filter, a single or over-long term is rejected
     * @param pageable already sanitized (sort whitelist and page size cap)
     */
    Page<ClientSummaryResponse> list(@Nullable String query, ListStatus status, Pageable pageable);

    /** @throws com.ramiaka.grooming.shared.error.exception.NotFoundException {@code CLIENT_NOT_FOUND} */
    ClientDetailResponse get(Long id);

    /**
     * Replaces the editable fields. Order: version format (400) → 404 → version (409) → catalog (422) → document (409).
     * A no-op update keeps the version and emits no audit event.
     */
    ClientDetailResponse update(Long id, UpdateClientRequest request);

    /** Idempotent: an already inactive client answers 200 without validating {@code version} (format is always checked). */
    ClientDetailResponse deactivate(Long id, String version);

    /** Idempotent: an already active client answers 200 without validating {@code version} (format is always checked). */
    ClientDetailResponse reactivate(Long id, String version);
}

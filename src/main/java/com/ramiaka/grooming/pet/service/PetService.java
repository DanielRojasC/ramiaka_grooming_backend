package com.ramiaka.grooming.pet.service;

import com.ramiaka.grooming.pet.PetApi;
import com.ramiaka.grooming.pet.controller.dto.CreatePetRequest;
import com.ramiaka.grooming.pet.controller.dto.PetDetailResponse;
import com.ramiaka.grooming.pet.controller.dto.PetProfilePhotoResponse;
import com.ramiaka.grooming.pet.controller.dto.PetProfilePhotoThumbnailResponse;
import com.ramiaka.grooming.pet.controller.dto.PetSummaryResponse;
import com.ramiaka.grooming.pet.controller.dto.UpdatePetRequest;
import com.ramiaka.grooming.shared.web.ListStatus;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PetService extends PetApi {

    /**
     * @param query raw {@code q} parameter; blank means no filter, a single or over-long term is rejected
     * @param clientId restricts the listing to one owner; an unknown id yields an empty page
     * @param pageable already sanitized (sort whitelist and page size cap)
     */
    Page<PetSummaryResponse> list(
            @Nullable String query, ListStatus status, @Nullable Long clientId, Pageable pageable);

    /** @throws com.ramiaka.grooming.shared.error.exception.NotFoundException {@code PET_NOT_FOUND} */
    PetDetailResponse get(Long id);

    /**
     * Decoded profile photo of an active or inactive pet. Reads only the photo column.
     *
     * @throws com.ramiaka.grooming.shared.error.exception.NotFoundException {@code PET_NOT_FOUND}, or
     *     {@code PET_PROFILE_PHOTO_NOT_FOUND} when the pet has no photo or the stored value cannot be decoded
     */
    PetProfilePhotoResponse getProfilePhoto(Long id);

    /**
     * {@code size=thumb} variant of a photo returned by {@link #getProfilePhoto}: a JPEG whose shorter side is at most
     * 160 px, cached in memory by content hash, or whether the original must be served instead (permanently or only
     * this time). Does not touch the database.
     */
    PetProfilePhotoThumbnailResponse getProfilePhotoThumbnail(PetProfilePhotoResponse photo);

    /**
     * Creates a pet for an existing owner. Order: validation 400 → idempotency → client 404 →
     * catalog/breed 422 → persist + audit {@code CREATED}. Inactive owners are accepted.
     */
    PetDetailResponse create(CreatePetRequest request, UUID idempotencyKey);

    /**
     * Replaces the editable fields. Order: version format (400) → 404 → version (409) → catalog/breed (422).
     * {@code clientId} is immutable. A no-op update keeps the version and emits no audit event.
     */
    PetDetailResponse update(Long id, UpdatePetRequest request);

    /** Idempotent: an already inactive pet answers 200 without validating {@code version} (format is always checked). */
    PetDetailResponse deactivate(Long id, String version);

    /** Idempotent: an already active pet answers 200 without validating {@code version} (format is always checked). */
    PetDetailResponse reactivate(Long id, String version);
}

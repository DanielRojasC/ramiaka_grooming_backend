package com.ramiaka.grooming.pet.repository.pet;

import com.ramiaka.grooming.pet.model.pet.PetListing;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.Repository;

/** Read-only pet listing that never selects {@code profile_photo_url} (ADR 0022). */
public interface PetListingRepository extends Repository<PetListing, Long>, JpaSpecificationExecutor<PetListing> {

    /** Page query that also loads species and breed, so mapping a page never triggers per-row selects. */
    @Override
    @EntityGraph(attributePaths = {"species", "breed"})
    Page<PetListing> findAll(Specification<PetListing> spec, Pageable pageable);
}

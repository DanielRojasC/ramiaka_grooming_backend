package com.ramiaka.grooming.pet.repository.pet;

import com.ramiaka.grooming.pet.model.pet.Pet;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface PetRepository extends JpaRepository<Pet, Long>, JpaSpecificationExecutor<Pet> {

    /** Page query that also loads species and breed, so mapping a page never triggers per-row selects. */
    @Override
    @EntityGraph(attributePaths = {"species", "breed"})
    Page<Pet> findAll(Specification<Pet> spec, Pageable pageable);

    /** Row lock for writes guarded by the {@code updatedAt} version token (R15). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pet p where p.id = :id")
    Optional<Pet> findByIdForUpdate(@Param("id") Long id);

    /** Reads only the photo column; empty when the pet does not exist or has no photo. */
    @Query("select p.profilePhotoUrl from Pet p where p.id = :id")
    Optional<String> findProfilePhotoUrlById(@Param("id") Long id);

    List<Pet> findByClientId(Long clientId);

    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("delete from Pet p where p.clientId = :clientId")
    void deleteByClientId(@Param("clientId") Long clientId);
}

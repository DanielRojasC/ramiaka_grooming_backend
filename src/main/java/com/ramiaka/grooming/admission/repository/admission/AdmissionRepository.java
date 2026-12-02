package com.ramiaka.grooming.admission.repository.admission;

import com.ramiaka.grooming.admission.model.admission.Admission;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdmissionRepository extends JpaRepository<Admission, Long>, JpaSpecificationExecutor<Admission> {

    @EntityGraph(attributePaths = {"status", "triageDecision"})
    @Query("select a from Admission a where a.id = :id")
    Optional<Admission> findByIdWithGraph(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select a from Admission a
            join fetch a.status
            join fetch a.triageDecision
            where a.id = :id
            """)
    Optional<Admission> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"status", "triageDecision"})
    Page<Admission> findAll(@Nullable Specification<Admission> spec, Pageable pageable);

    @Query("""
            select case when count(a) > 0 then true else false end
            from Admission a
            where a.petId = :petId
              and lower(a.status.name) <> lower(:acceptedDbName)
              and lower(a.status.name) <> lower(:voidedDbName)
              and (:excludeId is null or a.id <> :excludeId)
            """)
    boolean existsActiveForPet(
            @Param("petId") Long petId,
            @Param("acceptedDbName") String acceptedDbName,
            @Param("voidedDbName") String voidedDbName,
            @Param("excludeId") Long excludeId);
}

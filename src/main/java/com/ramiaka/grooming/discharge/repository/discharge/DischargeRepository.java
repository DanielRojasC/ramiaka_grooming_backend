package com.ramiaka.grooming.discharge.repository.discharge;

import com.ramiaka.grooming.discharge.model.discharge.Discharge;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DischargeRepository extends JpaRepository<Discharge, Long>, JpaSpecificationExecutor<Discharge> {

    boolean existsByGroomingSessionId(long groomingSessionId);

    @EntityGraph(attributePaths = {"status", "careRecommendation"})
    Optional<Discharge> findByGroomingSessionId(long groomingSessionId);

    @EntityGraph(attributePaths = {"status", "careRecommendation"})
    @Query("select d from Discharge d where d.id = :id")
    Optional<Discharge> findByIdWithGraph(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Discharge d where d.id = :id")
    Optional<Discharge> findByIdForUpdate(@Param("id") Long id);
}

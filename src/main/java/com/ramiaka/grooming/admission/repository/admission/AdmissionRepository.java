package com.ramiaka.grooming.admission.repository.admission;

import com.ramiaka.grooming.admission.model.admission.Admission;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdmissionRepository extends JpaRepository<Admission, Long>, JpaSpecificationExecutor<Admission> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Admission a where a.id = :id")
    Optional<Admission> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select case when count(a) > 0 then true else false end
            from Admission a
            where a.petId = :petId
              and lower(a.status.name) <> lower(:acceptedDbName)
              and (:excludeId is null or a.id <> :excludeId)
            """)
    boolean existsActiveForPet(
            @Param("petId") Long petId,
            @Param("acceptedDbName") String acceptedDbName,
            @Param("excludeId") Long excludeId);
}

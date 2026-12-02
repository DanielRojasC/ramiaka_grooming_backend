package com.ramiaka.grooming.grooming.repository.session;

import com.ramiaka.grooming.grooming.model.session.GroomingSession;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroomingSessionRepository extends JpaRepository<GroomingSession, Long> {

    @Query("select s.id as id, s.admissionId as admissionId from GroomingSession s where s.id in :ids")
    List<SessionAdmissionIdRow> findAdmissionIdsByIds(@Param("ids") Collection<Long> ids);

    boolean existsByAppointmentId(long appointmentId);

    boolean existsByAdmissionId(long admissionId);

    @EntityGraph(attributePaths = "status")
    Optional<GroomingSession> findByAdmissionId(long admissionId);

    @Query("""
            select case when count(s) > 0 then true else false end
            from GroomingSession s
            where s.petId = :petId
              and upper(s.status.name) <> upper(:finishedStatus)
              and upper(s.status.name) <> upper(:cancelledStatus)
            """)
    boolean existsActiveForPet(
            @Param("petId") long petId,
            @Param("finishedStatus") String finishedStatus,
            @Param("cancelledStatus") String cancelledStatus);

    @EntityGraph(attributePaths = "status")
    @Query(value = """
                    select s from GroomingSession s
                    where (:active = true
                           and upper(s.status.name) <> upper(:finishedStatus)
                           and upper(s.status.name) <> upper(:cancelledStatus))
                       or (:active = false and upper(s.status.name) = upper(:finishedStatus))
                    """, countQuery = """
                    select count(s) from GroomingSession s
                    where (:active = true
                           and upper(s.status.name) <> upper(:finishedStatus)
                           and upper(s.status.name) <> upper(:cancelledStatus))
                       or (:active = false and upper(s.status.name) = upper(:finishedStatus))
                    """)
    Page<GroomingSession> findByActive(
            @Param("active") boolean active,
            @Param("finishedStatus") String finishedStatus,
            @Param("cancelledStatus") String cancelledStatus,
            Pageable pageable);

    @Query("""
            select s from GroomingSession s
            join fetch s.status
            where s.id = :id
            """)
    Optional<GroomingSession> findByIdWithStatus(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select s from GroomingSession s
            join fetch s.status
            where s.id = :id
            """)
    Optional<GroomingSession> findByIdForUpdate(@Param("id") Long id);
}

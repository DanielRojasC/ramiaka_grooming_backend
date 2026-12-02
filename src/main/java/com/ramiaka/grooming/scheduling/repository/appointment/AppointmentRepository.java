package com.ramiaka.grooming.scheduling.repository.appointment;

import com.ramiaka.grooming.scheduling.model.appointment.Appointment;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {

    @EntityGraph(attributePaths = "status")
    @Override
    Page<Appointment> findAll(@Nullable Specification<Appointment> spec, Pageable pageable);

    @EntityGraph(attributePaths = "status")
    @Query("select a from Appointment a where a.id = :id")
    Optional<Appointment> findByIdWithStatus(@Param("id") Long id);

    @EntityGraph(attributePaths = "status")
    @Query("""
            select a from Appointment a
            where a.scheduledDate = :date
              and lower(a.status.name) in :statusNames
            """)
    List<Appointment> findByScheduledDateAndStatusNames(
            @Param("date") LocalDate date, @Param("statusNames") Collection<String> statusNames);

    @Query(value = """
                    select a.id as appointmentId,
                           (select i.id from business.intake i
                             where i.appointment_id = a.id
                             order by i.id desc limit 1) as admissionId,
                           (select t.id from business.attention t
                             where t.appointment_id = a.id
                             order by t.id desc limit 1) as groomingSessionId,
                           (select st.name from business.attention t
                             join config.status st on st.id = t.status_id
                             where t.appointment_id = a.id
                             order by t.id desc limit 1) as groomingSessionStatusName,
                           (select d.id from business.discharge d
                             where d.appointment_id = a.id
                             order by d.id desc limit 1) as dischargeId,
                           (select st.name from business.discharge d
                             join config.status st on st.id = d.status_id
                             where d.appointment_id = a.id
                             order by d.id desc limit 1) as dischargeStatusName
                    from business.appointment a
                    where a.id in (:ids)
                    """, nativeQuery = true)
    List<AppointmentLinkRow> findLinksByAppointmentIds(@Param("ids") Collection<Long> ids);

    @Query(value = """
                    select i.id as id, st.name as statusName, i.received_at as receivedAt
                    from business.intake i
                    join config.status st on st.id = i.status_id
                    where i.appointment_id = :appointmentId
                    order by i.id desc
                    limit 1
                    """, nativeQuery = true)
    Optional<AppointmentAdmissionLink> findAdmissionLink(@Param("appointmentId") long appointmentId);

    @Query(value = """
                    select t.id as id,
                           st.name as statusName,
                           t.started_at as startedAt,
                           t.finished_at as finishedAt,
                           (select count(*) from business.attention_checklist c
                             where c.attention_id = t.id
                               and (c.is_done = true or c.is_skipped = true)) as completedSteps,
                           (select count(*) from business.attention_checklist c
                             where c.attention_id = t.id) as totalSteps
                    from business.attention t
                    join config.status st on st.id = t.status_id
                    where t.appointment_id = :appointmentId
                    order by t.id desc
                    limit 1
                    """, nativeQuery = true)
    Optional<AppointmentSessionLink> findSessionLink(@Param("appointmentId") long appointmentId);

    @Query(value = """
                    select d.id as id, st.name as statusName, d.delivered_at as deliveredAt
                    from business.discharge d
                    join config.status st on st.id = d.status_id
                    where d.appointment_id = :appointmentId
                    order by d.id desc
                    limit 1
                    """, nativeQuery = true)
    Optional<AppointmentDischargeLink> findDischargeLink(@Param("appointmentId") long appointmentId);
}

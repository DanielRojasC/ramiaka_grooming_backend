package com.ramiaka.grooming.grooming.repository.checklist;

import com.ramiaka.grooming.grooming.model.checklist.SessionChecklistItem;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SessionChecklistItemRepository extends JpaRepository<SessionChecklistItem, Long> {

    @Query("""
            select i from SessionChecklistItem i
            join fetch i.status
            where i.session.id = :sessionId
            order by i.serviceStepId asc, i.id asc
            """)
    List<SessionChecklistItem> findBySessionIdOrdered(@Param("sessionId") long sessionId);

    @Query("""
            select i.session.id as sessionId,
                   count(i) as totalSteps,
                   coalesce(sum(case when i.done = true or i.skipped = true then 1L else 0L end), 0L) as completedSteps
            from SessionChecklistItem i
            where i.session.id in :sessionIds
            group by i.session.id
            """)
    List<ChecklistProgressRow> countProgressBySessionIds(@Param("sessionIds") Collection<Long> sessionIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select i from SessionChecklistItem i
            join fetch i.status
            join fetch i.session
            where i.id = :id
            """)
    Optional<SessionChecklistItem> findByIdForUpdate(@Param("id") Long id);

    @Modifying(clearAutomatically = true)
    @Query("delete from SessionChecklistItem i where i.session.id = :sessionId")
    int deleteBySessionId(@Param("sessionId") long sessionId);
}

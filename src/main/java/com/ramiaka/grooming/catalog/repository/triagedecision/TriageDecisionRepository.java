package com.ramiaka.grooming.catalog.repository.triagedecision;

import com.ramiaka.grooming.catalog.model.triagedecision.TriageDecision;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TriageDecisionRepository extends JpaRepository<TriageDecision, Long> {

    List<TriageDecision> findByActiveTrueOrderByIdAsc();

    Optional<TriageDecision> findFirstByNameIgnoreCaseAndActiveTrueOrderByIdAsc(String name);

    Optional<TriageDecision> findFirstByActiveTrueOrderByIdAsc();
}

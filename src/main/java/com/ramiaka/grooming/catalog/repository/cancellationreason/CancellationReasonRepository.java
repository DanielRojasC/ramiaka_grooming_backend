package com.ramiaka.grooming.catalog.repository.cancellationreason;

import com.ramiaka.grooming.catalog.model.cancellationreason.CancellationReason;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CancellationReasonRepository extends JpaRepository<CancellationReason, Long> {

    List<CancellationReason> findByActiveTrueOrderByIdAsc();
}

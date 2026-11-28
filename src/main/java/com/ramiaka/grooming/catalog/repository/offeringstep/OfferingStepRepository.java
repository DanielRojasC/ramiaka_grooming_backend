package com.ramiaka.grooming.catalog.repository.offeringstep;

import com.ramiaka.grooming.catalog.model.offeringstep.OfferingStep;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfferingStepRepository extends JpaRepository<OfferingStep, Long> {

    List<OfferingStep> findByCategory_IdAndActiveTrueOrderByIdAsc(long categoryId);
}

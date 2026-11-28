package com.ramiaka.grooming.catalog.repository.ageunit;

import com.ramiaka.grooming.catalog.model.ageunit.AgeUnit;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgeUnitRepository extends JpaRepository<AgeUnit, Long> {

    List<AgeUnit> findByActiveTrue();
}

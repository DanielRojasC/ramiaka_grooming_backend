package com.ramiaka.grooming.catalog.repository.coattype;

import com.ramiaka.grooming.catalog.model.coattype.CoatType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CoatTypeRepository extends JpaRepository<CoatType, Long> {

    List<CoatType> findByActiveTrue();
}

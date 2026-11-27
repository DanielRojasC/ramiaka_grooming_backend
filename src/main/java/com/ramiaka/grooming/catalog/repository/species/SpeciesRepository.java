package com.ramiaka.grooming.catalog.repository.species;

import com.ramiaka.grooming.catalog.model.species.Species;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpeciesRepository extends JpaRepository<Species, Long> {

    List<Species> findByActiveTrue();
}

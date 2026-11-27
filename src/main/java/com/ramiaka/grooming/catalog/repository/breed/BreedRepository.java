package com.ramiaka.grooming.catalog.repository.breed;

import com.ramiaka.grooming.catalog.model.breed.Breed;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BreedRepository extends JpaRepository<Breed, Long> {

    List<Breed> findBySpeciesIdAndActiveTrue(Long speciesId);
}

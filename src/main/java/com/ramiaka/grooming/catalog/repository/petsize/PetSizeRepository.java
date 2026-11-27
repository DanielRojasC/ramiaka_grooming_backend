package com.ramiaka.grooming.catalog.repository.petsize;

import com.ramiaka.grooming.catalog.model.petsize.PetSize;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PetSizeRepository extends JpaRepository<PetSize, Long> {

    List<PetSize> findByActiveTrue();
}

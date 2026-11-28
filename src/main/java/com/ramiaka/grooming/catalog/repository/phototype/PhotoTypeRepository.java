package com.ramiaka.grooming.catalog.repository.phototype;

import com.ramiaka.grooming.catalog.model.phototype.PhotoType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhotoTypeRepository extends JpaRepository<PhotoType, Long> {

    Optional<PhotoType> findByNameIgnoreCase(String name);
}

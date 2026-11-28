package com.ramiaka.grooming.catalog.repository.status;

import com.ramiaka.grooming.catalog.model.status.Status;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatusRepository extends JpaRepository<Status, Long> {

    Optional<Status> findByNameIgnoreCase(String name);
}

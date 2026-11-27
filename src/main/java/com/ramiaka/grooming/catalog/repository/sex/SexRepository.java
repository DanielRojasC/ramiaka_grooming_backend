package com.ramiaka.grooming.catalog.repository.sex;

import com.ramiaka.grooming.catalog.model.sex.Sex;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SexRepository extends JpaRepository<Sex, Long> {

    List<Sex> findByActiveTrue();
}

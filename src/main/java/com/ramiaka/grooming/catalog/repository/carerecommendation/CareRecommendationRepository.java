package com.ramiaka.grooming.catalog.repository.carerecommendation;

import com.ramiaka.grooming.catalog.model.carerecommendation.CareRecommendation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CareRecommendationRepository extends JpaRepository<CareRecommendation, Long> {

    List<CareRecommendation> findByActiveTrueOrderByIdAsc();
}

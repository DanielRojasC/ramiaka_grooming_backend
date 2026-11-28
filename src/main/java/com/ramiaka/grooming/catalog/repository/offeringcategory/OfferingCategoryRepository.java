package com.ramiaka.grooming.catalog.repository.offeringcategory;

import com.ramiaka.grooming.catalog.model.offeringcategory.OfferingCategory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfferingCategoryRepository extends JpaRepository<OfferingCategory, Long> {

    List<OfferingCategory> findByActiveTrueOrderByIdAsc();
}

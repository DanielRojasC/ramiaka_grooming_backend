package com.ramiaka.grooming.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Public API of the catalog module for other modules (scheduling, grooming, admission). */
public interface CatalogApi {

    /**
     * Active offering category required for walk-in admissions.
     *
     * @throws com.ramiaka.grooming.shared.error.exception.BusinessRuleException {@code CATALOG_ENTRY_NOT_FOUND}
     *     when missing, or {@code SERVICE_CATEGORY_INACTIVE} when inactive
     */
    OfferingCategorySnapshot requireActiveCategory(long categoryId);

    /** Category by id (active or not); empty when missing. */
    Optional<OfferingCategorySnapshot> findCategoryById(long categoryId);

    /** Categories by ids (active or not); missing ids are absent from the result. */
    Map<Long, OfferingCategorySnapshot> findCategoriesByIds(Collection<Long> categoryIds);

    /** Active steps of a category ordered by id ascending (empty list if none). */
    List<OfferingStepSnapshot> listActiveStepsByCategoryId(long categoryId);

    /** Steps by ids (active or not); missing ids are absent from the result. */
    List<OfferingStepSnapshot> findStepsByIds(Collection<Long> stepIds);
}

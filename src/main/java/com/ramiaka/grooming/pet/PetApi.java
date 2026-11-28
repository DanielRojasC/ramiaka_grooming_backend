package com.ramiaka.grooming.pet;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface PetApi {

    List<PetSnapshot> createForClient(long clientId, List<NewPetCommand> pets);

    /**
     * Active pet required for creating/registering an admission.
     *
     * @throws com.ramiaka.grooming.shared.error.exception.NotFoundException {@code PET_NOT_FOUND}
     * @throws com.ramiaka.grooming.shared.error.exception.BusinessRuleException {@code PET_INACTIVE}
     */
    PetSnapshot requireActive(long petId);

    /** Snapshots of the given pets; missing ids are absent from the map. */
    Map<Long, PetSnapshot> findSnapshotsByIds(Collection<Long> ids);

    /**
     * Ids of pets whose name contains {@code term} (case-insensitive).
     *
     * @param term already validated and trimmed search text (see {@code SearchTerm}); never blank
     */
    List<Long> findIdsMatchingName(String term);
}

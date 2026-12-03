package com.ramiaka.grooming.client;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface ClientApi {

    ClientSnapshot create(NewClientCommand command);

    /**
     * Ids of the clients (active or not) whose first name, last name, full name, phones or email contain {@code term}.
     *
     * @param term already validated and trimmed search text (see {@code SearchTerm}); never blank
     */
    List<Long> findIdsMatching(String term);

    /** Contact data of the given clients in a single query; ids that do not exist are absent from the result. */
    Map<Long, ClientContact> findContactsByIds(Collection<Long> ids);

    /**
     * Active or inactive client required for linking a pet (R1). Inactive owners are allowed.
     *
     * @throws com.ramiaka.grooming.shared.error.exception.NotFoundException {@code CLIENT_NOT_FOUND}
     */
    ClientContact requireExisting(long clientId);
}

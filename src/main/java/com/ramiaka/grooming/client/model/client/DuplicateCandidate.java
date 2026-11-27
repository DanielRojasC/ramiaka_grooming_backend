package com.ramiaka.grooming.client.model.client;

import com.ramiaka.grooming.shared.error.ConflictItem;

public record DuplicateCandidate(Long id, String firstName, String lastName, String primaryPhone) {

    public ConflictItem toConflictItem() {
        return new ConflictItem(id, firstName + " " + lastName + " · " + primaryPhone);
    }
}

package com.ramiaka.grooming.grooming.repository.session;

/** Projection: grooming session id → admission id. */
public interface SessionAdmissionIdRow {

    Long getId();

    Long getAdmissionId();
}

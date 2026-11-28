package com.ramiaka.grooming.grooming.repository.checklist;

/** Aggregate checklist counts per grooming session. */
public interface ChecklistProgressRow {

    Long getSessionId();

    long getTotalSteps();

    long getCompletedSteps();
}

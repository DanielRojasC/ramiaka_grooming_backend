package com.ramiaka.grooming.client;

/** Minimum identification and call data of a client, for other modules that list their own records. */
public record ClientContact(Long id, String fullName, String primaryPhone) {}

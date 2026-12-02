package com.ramiaka.grooming.integration.service.support;

import com.ramiaka.grooming.integration.model.GoogleCalendarCredential;
import com.ramiaka.grooming.integration.repository.GoogleCalendarCredentialRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Persists Google OAuth tokens in an isolated TX (safe from scheduling afterCommit hooks). */
@Service
public class GoogleCalendarCredentialStore {

    private final GoogleCalendarCredentialRepository credentials;

    public GoogleCalendarCredentialStore(GoogleCalendarCredentialRepository credentials) {
        this.credentials = credentials;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void save(GoogleCalendarCredential credential) {
        credentials.saveAndFlush(credential);
    }
}

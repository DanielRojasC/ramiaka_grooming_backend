package com.ramiaka.grooming.integration.service;

import com.ramiaka.grooming.integration.controller.dto.GoogleCalendarStatusResponse;
import com.ramiaka.grooming.integration.controller.dto.GoogleOAuthCallbackRequest;
import com.ramiaka.grooming.integration.controller.dto.GoogleOAuthStartRequest;
import com.ramiaka.grooming.integration.controller.dto.GoogleOAuthStartResponse;

public interface GoogleCalendarIntegrationService {

    GoogleCalendarStatusResponse status(long userId);

    GoogleOAuthStartResponse startOAuth(long userId, GoogleOAuthStartRequest request);

    GoogleCalendarStatusResponse completeOAuth(long userId, GoogleOAuthCallbackRequest request);

    void disconnect(long userId);
}

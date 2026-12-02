package com.ramiaka.grooming.integration.controller;

import com.ramiaka.grooming.integration.controller.dto.GoogleCalendarStatusResponse;
import com.ramiaka.grooming.integration.controller.dto.GoogleOAuthCallbackRequest;
import com.ramiaka.grooming.integration.controller.dto.GoogleOAuthStartRequest;
import com.ramiaka.grooming.integration.controller.dto.GoogleOAuthStartResponse;
import com.ramiaka.grooming.integration.service.GoogleCalendarIntegrationService;
import com.ramiaka.grooming.shared.security.CurrentUser;
import com.ramiaka.grooming.shared.web.ApiPaths;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.GOOGLE_CALENDAR)
public class GoogleCalendarController {

    private final GoogleCalendarIntegrationService service;
    private final CurrentUser currentUser;

    public GoogleCalendarController(GoogleCalendarIntegrationService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public GoogleCalendarStatusResponse status() {
        return service.status(currentUser.id());
    }

    @PostMapping("/oauth/start")
    public GoogleOAuthStartResponse start(@Valid @RequestBody GoogleOAuthStartRequest request) {
        return service.startOAuth(currentUser.id(), request);
    }

    @PostMapping("/oauth/callback")
    public GoogleCalendarStatusResponse callback(@Valid @RequestBody GoogleOAuthCallbackRequest request) {
        return service.completeOAuth(currentUser.id(), request);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disconnect() {
        service.disconnect(currentUser.id());
    }
}

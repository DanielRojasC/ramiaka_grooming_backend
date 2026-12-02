package com.ramiaka.grooming.integration.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GoogleOAuthCallbackRequest(
        @NotBlank @Size(max = 2048) String code,
        @NotBlank @Size(max = 128) String state,
        @NotBlank @Size(max = 128) String codeVerifier,
        @NotBlank @Size(max = 512) String redirectUri) {}

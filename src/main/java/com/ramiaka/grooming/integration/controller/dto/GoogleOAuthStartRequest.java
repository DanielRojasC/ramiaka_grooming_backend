package com.ramiaka.grooming.integration.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GoogleOAuthStartRequest(
        @NotBlank @Size(max = 128) String codeChallenge,
        @NotBlank @Pattern(regexp = "S256") String codeChallengeMethod,
        @NotBlank @Size(max = 512) String redirectUri) {}

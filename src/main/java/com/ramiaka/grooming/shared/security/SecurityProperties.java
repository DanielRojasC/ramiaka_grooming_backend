package com.ramiaka.grooming.shared.security;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("ramiaka.security")
public record SecurityProperties(
        @NotBlank @Size(min = 43) String jwtSecret,
        @NotNull Duration accessTokenTtl,
        @NotNull Duration refreshTokenTtl,
        @NotNull Duration passwordResetTtl,
        @Min(3) int maxFailedAttempts,
        @NotNull Duration lockoutDuration,
        /** Application role until the BD exposes one (ADR 0004). Values: ADMIN, GROOMER, RECEPTIONIST. */
        @NotBlank String defaultRole,
        @NotEmpty List<String> corsAllowedOrigins) {}

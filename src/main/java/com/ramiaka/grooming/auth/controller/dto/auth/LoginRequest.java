package com.ramiaka.grooming.auth.controller.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Size(min = 1, max = 128) String password) {}

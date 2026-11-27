package com.ramiaka.grooming.auth.controller;

import com.ramiaka.grooming.auth.controller.dto.auth.LoginRequest;
import com.ramiaka.grooming.auth.controller.dto.auth.LogoutRequest;
import com.ramiaka.grooming.auth.controller.dto.auth.RefreshRequest;
import com.ramiaka.grooming.auth.controller.dto.auth.TokenResponse;
import com.ramiaka.grooming.auth.controller.dto.password.ChangePasswordRequest;
import com.ramiaka.grooming.auth.controller.dto.password.ForgotPasswordRequest;
import com.ramiaka.grooming.auth.controller.dto.password.ResetPasswordRequest;
import com.ramiaka.grooming.auth.service.AuthService;
import com.ramiaka.grooming.shared.web.ApiPaths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.AUTH)
@Tag(name = "Auth", description = "Autenticación y sesión")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/login")
    @Operation(summary = "Inicia sesión y emite access + refresh tokens")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rota el refresh token y emite un nuevo par")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return auth.refresh(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Revoca la familia del refresh token")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        auth.logout(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password/forgot")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Solicita restablecimiento de contraseña (siempre 202)")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        auth.forgotPassword(request);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/password/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Restablece la contraseña con un token de un solo uso")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        auth.resetPassword(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password/change")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cambia la contraseña del usuario autenticado")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        auth.changePassword(request);
        return ResponseEntity.noContent().build();
    }
}

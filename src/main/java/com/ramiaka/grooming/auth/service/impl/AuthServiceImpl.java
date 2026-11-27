package com.ramiaka.grooming.auth.service.impl;

import com.ramiaka.grooming.audit.AuditAction;
import com.ramiaka.grooming.audit.AuditRecorder;
import com.ramiaka.grooming.auth.controller.dto.auth.LoginRequest;
import com.ramiaka.grooming.auth.controller.dto.auth.LogoutRequest;
import com.ramiaka.grooming.auth.controller.dto.auth.RefreshRequest;
import com.ramiaka.grooming.auth.controller.dto.auth.TokenResponse;
import com.ramiaka.grooming.auth.controller.dto.password.ChangePasswordRequest;
import com.ramiaka.grooming.auth.controller.dto.password.ForgotPasswordRequest;
import com.ramiaka.grooming.auth.controller.dto.password.ResetPasswordRequest;
import com.ramiaka.grooming.auth.controller.dto.user.CurrentUserResponse;
import com.ramiaka.grooming.auth.exception.InvalidCredentialsException;
import com.ramiaka.grooming.auth.exception.SessionRevokedException;
import com.ramiaka.grooming.auth.exception.enums.AuthError;
import com.ramiaka.grooming.auth.model.user.User;
import com.ramiaka.grooming.auth.repository.user.UserRepository;
import com.ramiaka.grooming.auth.service.AuthService;
import com.ramiaka.grooming.auth.service.support.AccessTokenIssuer;
import com.ramiaka.grooming.auth.service.support.LoginGuard;
import com.ramiaka.grooming.auth.service.support.PasswordPolicy;
import com.ramiaka.grooming.auth.service.support.PasswordResetRegistry;
import com.ramiaka.grooming.auth.service.support.RefreshTokenStore;
import com.ramiaka.grooming.shared.error.exception.BusinessRuleException;
import com.ramiaka.grooming.shared.error.exception.NotFoundException;
import com.ramiaka.grooming.shared.security.CurrentUser;
import com.ramiaka.grooming.shared.security.SecurityProperties;
import com.ramiaka.grooming.shared.security.config.JwtConfig;
import java.time.Clock;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);
    private static final String ENTITY_USER = "User";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final AccessTokenIssuer tokenIssuer;
    private final RefreshTokenStore refreshTokenStore;
    private final PasswordResetRegistry passwordResetRegistry;
    private final LoginGuard loginGuard;
    private final SecurityProperties securityProperties;
    private final AuditRecorder auditRecorder;
    private final CurrentUser currentUser;
    private final Clock clock;
    private final Environment environment;
    private final String timingSafeHash;

    public AuthServiceImpl(
            UserRepository users,
            PasswordEncoder passwordEncoder,
            PasswordPolicy passwordPolicy,
            AccessTokenIssuer tokenIssuer,
            RefreshTokenStore refreshTokenStore,
            PasswordResetRegistry passwordResetRegistry,
            LoginGuard loginGuard,
            SecurityProperties securityProperties,
            AuditRecorder auditRecorder,
            CurrentUser currentUser,
            Clock clock,
            Environment environment) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.tokenIssuer = tokenIssuer;
        this.refreshTokenStore = refreshTokenStore;
        this.passwordResetRegistry = passwordResetRegistry;
        this.loginGuard = loginGuard;
        this.securityProperties = securityProperties;
        this.auditRecorder = auditRecorder;
        this.currentUser = currentUser;
        this.clock = clock;
        this.environment = environment;
        this.timingSafeHash = passwordEncoder.encode("timing-safe-dummy-password");
    }

    @Override
    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        var email = User.normalizeEmail(request.email());
        var user = users.findByEmail(email).orElse(null);
        var now = clock.instant();

        if (loginGuard.isLocked(email, now)) {
            auditRecorder.recordSecurityEvent(
                    AuditAction.ACCOUNT_LOCKED,
                    ENTITY_USER,
                    user == null ? null : user.getId(),
                    Map.of("reason", "still_locked"));
            throw new BusinessRuleException(AuthError.ACCOUNT_LOCKED);
        }

        if (user == null) {
            passwordEncoder.matches(request.password(), timingSafeHash);
            loginGuard.registerFailure(
                    email, now, securityProperties.maxFailedAttempts(), securityProperties.lockoutDuration());
            auditRecorder.recordSecurityEvent(
                    AuditAction.LOGIN_FAILED, ENTITY_USER, null, Map.of("reason", "unknown_email"));
            throw new InvalidCredentialsException();
        }

        if (!user.isActive()) {
            passwordEncoder.matches(request.password(), timingSafeHash);
            auditRecorder.recordSecurityEvent(
                    AuditAction.LOGIN_FAILED, ENTITY_USER, user.getId(), Map.of("reason", "inactive"));
            throw new InvalidCredentialsException();
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            loginGuard.registerFailure(
                    email, now, securityProperties.maxFailedAttempts(), securityProperties.lockoutDuration());
            auditRecorder.recordSecurityEvent(
                    AuditAction.LOGIN_FAILED, ENTITY_USER, user.getId(), Map.of("reason", "bad_password"));
            if (loginGuard.justLocked(email, now)) {
                auditRecorder.recordSecurityEvent(
                        AuditAction.ACCOUNT_LOCKED, ENTITY_USER, user.getId(), Map.of("reason", "max_attempts"));
            }
            throw new InvalidCredentialsException();
        }

        loginGuard.registerSuccess(email);
        var tokens = issueTokenPair(user, refreshTokenStore.newFamilyId());
        auditRecorder.record(AuditAction.LOGIN_SUCCEEDED, ENTITY_USER, user.getId(), Map.of());
        return tokens;
    }

    @Override
    @Transactional(readOnly = true)
    public TokenResponse refresh(RefreshRequest request) {
        var now = clock.instant();
        Jwt jwt;
        try {
            jwt = tokenIssuer.decodeRequired(request.refreshToken(), JwtConfig.USE_REFRESH);
        } catch (JwtException ex) {
            throw new SessionRevokedException();
        }

        var jti = jwt.getId();
        if (jti == null || jti.isBlank()) {
            throw new SessionRevokedException();
        }

        var consume = refreshTokenStore.consume(jti, now);
        switch (consume.status()) {
            case UNKNOWN, REVOKED -> throw new SessionRevokedException();
            case REUSE -> {
                auditRecorder.recordSecurityEvent(
                        AuditAction.REFRESH_TOKEN_REUSE_DETECTED,
                        ENTITY_USER,
                        consume.userId(),
                        Map.of("familyId", String.valueOf(consume.familyId())));
                throw new SessionRevokedException();
            }
            case OK -> {
                // continue
            }
        }

        var user = users.findById(consume.userId()).orElseThrow(SessionRevokedException::new);
        if (!user.isActive()) {
            refreshTokenStore.revokeFamily(consume.familyId(), now);
            throw new SessionRevokedException();
        }

        return issueTokenPair(user, consume.familyId());
    }

    @Override
    public void logout(LogoutRequest request) {
        var now = clock.instant();
        try {
            var jwt = tokenIssuer.decodeRequired(request.refreshToken(), JwtConfig.USE_REFRESH);
            var jti = jwt.getId();
            var userId = tokenIssuer.subjectAsLong(jwt);
            if (jti != null) {
                refreshTokenStore.revokeByJti(jti, now);
            }
            auditRecorder.record(AuditAction.LOGOUT, ENTITY_USER, userId, Map.of());
        } catch (JwtException ignored) {
            // Idempotent logout: invalid token is a no-op.
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void forgotPassword(ForgotPasswordRequest request) {
        var email = User.normalizeEmail(request.email());
        users.findByEmail(email).ifPresent(user -> {
            var issued = tokenIssuer.issuePasswordReset(user);
            passwordResetRegistry.activate(user.getId(), issued.jti());
            if (environment.acceptsProfiles(Profiles.of("local", "test"))) {
                log.debug("Password reset token issued for local/test (no PII)");
                log.debug("Password reset path=/api/v1/auth/password/reset token={}", issued.token());
            }
        });
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        Jwt jwt;
        try {
            jwt = tokenIssuer.decodeRequired(request.token(), JwtConfig.USE_PASSWORD_RESET);
        } catch (JwtException ex) {
            throw new BusinessRuleException(AuthError.INVALID_RESET_TOKEN);
        }
        var jti = jwt.getId();
        var userId = tokenIssuer.subjectAsLong(jwt);
        if (jti == null || !passwordResetRegistry.isActive(userId, jti)) {
            throw new BusinessRuleException(AuthError.INVALID_RESET_TOKEN);
        }
        var user = users.findById(userId).orElseThrow(() -> new BusinessRuleException(AuthError.INVALID_RESET_TOKEN));
        if (!user.isActive()) {
            throw new BusinessRuleException(AuthError.INVALID_RESET_TOKEN);
        }
        passwordPolicy.validate(request.newPassword(), user.getEmail());
        user.changePassword(passwordEncoder.encode(request.newPassword()));
        users.save(user);
        passwordResetRegistry.clear(userId, jti);
        refreshTokenStore.revokeAllForUser(user.getId(), clock.instant());
        auditRecorder.record(AuditAction.PASSWORD_RESET, ENTITY_USER, user.getId(), Map.of());
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        var user = users.findById(currentUser.id()).orElseThrow(() -> new NotFoundException(AuthError.UNAUTHORIZED));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        passwordPolicy.validate(request.newPassword(), user.getEmail());
        user.changePassword(passwordEncoder.encode(request.newPassword()));
        users.save(user);
        refreshTokenStore.revokeAllForUser(user.getId(), clock.instant());
        auditRecorder.record(AuditAction.PASSWORD_CHANGED, ENTITY_USER, user.getId(), Map.of());
    }

    @Override
    @Transactional(readOnly = true)
    public CurrentUserResponse me() {
        var user = users.findById(currentUser.id()).orElseThrow(() -> new NotFoundException(AuthError.UNAUTHORIZED));
        return CurrentUserResponse.from(user, tokenIssuer.defaultRole());
    }

    private TokenResponse issueTokenPair(User user, String familyId) {
        var access = tokenIssuer.issueAccess(user);
        var refresh = tokenIssuer.issueRefresh(user, familyId);
        refreshTokenStore.register(refresh.jti(), user.getId(), familyId, refresh.expiresAt());
        return TokenResponse.of(access.token(), access.expiresAt(), refresh.token(), refresh.expiresAt());
    }
}

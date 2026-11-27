package com.ramiaka.grooming.auth.service.support;

import com.ramiaka.grooming.auth.model.user.User;
import com.ramiaka.grooming.auth.model.user.enums.Role;
import com.ramiaka.grooming.shared.security.SecurityProperties;
import com.ramiaka.grooming.shared.security.config.JwtConfig;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

/**
 * Issues access, refresh and password-reset JWTs (no opaque-token tables — ADR 0004).
 */
@Component
public class AccessTokenIssuer {

    private final JwtEncoder encoder;
    private final JwtDecoder internalDecoder;
    private final SecurityProperties properties;
    private final Clock clock;

    public AccessTokenIssuer(JwtEncoder encoder, SecretKey jwtSigningKey, SecurityProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
        var decoder = NimbusJwtDecoder.withSecretKey(jwtSigningKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(JwtConfig.ISSUER),
                new JwtClaimValidator<List<String>>(
                        JwtClaimNames.AUD, aud -> aud != null && aud.contains(JwtConfig.AUDIENCE))));
        this.internalDecoder = decoder;
    }

    public Role defaultRole() {
        return Role.valueOf(properties.defaultRole());
    }

    public IssuedAccessToken issueAccess(User user) {
        var now = clock.instant();
        var expiresAt = now.plus(properties.accessTokenTtl());
        var jti = UUID.randomUUID().toString();
        var claims = baseClaims(user.getId(), now, expiresAt, jti)
                .claim(JwtConfig.CLAIM_TOKEN_USE, JwtConfig.USE_ACCESS)
                .claim("role", defaultRole().name())
                .build();
        return new IssuedAccessToken(encode(claims), expiresAt, jti);
    }

    public IssuedRefreshToken issueRefresh(User user, String familyId) {
        var now = clock.instant();
        var expiresAt = now.plus(properties.refreshTokenTtl());
        var jti = UUID.randomUUID().toString();
        var claims = baseClaims(user.getId(), now, expiresAt, jti)
                .claim(JwtConfig.CLAIM_TOKEN_USE, JwtConfig.USE_REFRESH)
                .claim(JwtConfig.CLAIM_FAMILY_ID, familyId)
                .build();
        return new IssuedRefreshToken(encode(claims), expiresAt, jti, familyId);
    }

    public IssuedPasswordResetToken issuePasswordReset(User user) {
        var now = clock.instant();
        var expiresAt = now.plus(properties.passwordResetTtl());
        var jti = UUID.randomUUID().toString();
        var claims = baseClaims(user.getId(), now, expiresAt, jti)
                .claim(JwtConfig.CLAIM_TOKEN_USE, JwtConfig.USE_PASSWORD_RESET)
                .build();
        return new IssuedPasswordResetToken(encode(claims), expiresAt, jti);
    }

    public Jwt decodeRequired(String token, String expectedUse) {
        var jwt = internalDecoder.decode(token);
        var use = jwt.getClaimAsString(JwtConfig.CLAIM_TOKEN_USE);
        if (!expectedUse.equals(use)) {
            throw new JwtException("Unexpected token_use");
        }
        return jwt;
    }

    public Long subjectAsLong(Jwt jwt) {
        try {
            return Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new JwtException("Invalid subject");
        }
    }

    private JwtClaimsSet.Builder baseClaims(Long userId, Instant now, Instant expiresAt, String jti) {
        return JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .audience(List.of(JwtConfig.AUDIENCE))
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .id(jti);
    }

    private String encode(JwtClaimsSet claims) {
        return encoder.encode(JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    public record IssuedAccessToken(String token, Instant expiresAt, String jti) {}

    public record IssuedRefreshToken(String token, Instant expiresAt, String jti, String familyId) {}

    public record IssuedPasswordResetToken(String token, Instant expiresAt, String jti) {}
}

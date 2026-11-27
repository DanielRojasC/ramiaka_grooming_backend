package com.ramiaka.grooming.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ramiaka.grooming.auth.controller.dto.auth.LoginRequest;
import com.ramiaka.grooming.auth.controller.dto.auth.TokenResponse;
import com.ramiaka.grooming.auth.service.AuthService;
import com.ramiaka.grooming.shared.error.handler.GlobalExceptionHandler;
import com.ramiaka.grooming.shared.error.mapper.ConstraintErrorMapper;
import com.ramiaka.grooming.shared.security.CurrentUser;
import com.ramiaka.grooming.shared.security.SecurityProperties;
import com.ramiaka.grooming.shared.security.config.JwtConfig;
import com.ramiaka.grooming.shared.security.config.SecurityConfig;
import com.ramiaka.grooming.shared.security.handler.ProblemAccessDeniedHandler;
import com.ramiaka.grooming.shared.security.handler.ProblemAuthenticationEntryPoint;
import com.ramiaka.grooming.shared.web.ApiPaths;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AuthController.class)
@Import({
    SecurityConfig.class,
    JwtConfig.class,
    GlobalExceptionHandler.class,
    ConstraintErrorMapper.class,
    ProblemAuthenticationEntryPoint.class,
    ProblemAccessDeniedHandler.class,
    CurrentUser.class
})
@EnableConfigurationProperties(SecurityProperties.class)
@TestPropertySource(
        properties = {
            "ramiaka.security.jwt-secret=dGVzdC1qd3Qtc2VjcmV0LWZvci1yYW1pYWthLWl0LXRlc3RzLW9ubHktNDhieXRlcwo=",
            "ramiaka.security.access-token-ttl=15m",
            "ramiaka.security.refresh-token-ttl=30d",
            "ramiaka.security.password-reset-ttl=30m",
            "ramiaka.security.max-failed-attempts=5",
            "ramiaka.security.lockout-duration=15m",
            "ramiaka.security.default-role=ADMIN",
            "ramiaka.security.cors-allowed-origins=http://localhost:5000"
        })
class AuthControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AuthService authService;

    @Test
    void loginReturnsTokenResponse() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(TokenResponse.of(
                        "access",
                        Instant.parse("2026-03-25T12:15:00Z"),
                        "refresh",
                        Instant.parse("2026-04-25T12:00:00Z")));

        mockMvc.perform(post(ApiPaths.AUTH + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@ramiaka.local","password":"RamiakaAdmin123!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access"))
                .andExpect(jsonPath("$.refreshToken").value("refresh"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }
}

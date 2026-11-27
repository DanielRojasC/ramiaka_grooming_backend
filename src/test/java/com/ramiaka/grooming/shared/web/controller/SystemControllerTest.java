package com.ramiaka.grooming.shared.web.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ramiaka.grooming.shared.error.handler.GlobalExceptionHandler;
import com.ramiaka.grooming.shared.error.mapper.ConstraintErrorMapper;
import com.ramiaka.grooming.shared.security.CurrentUser;
import com.ramiaka.grooming.shared.security.SecurityProperties;
import com.ramiaka.grooming.shared.security.config.JwtConfig;
import com.ramiaka.grooming.shared.security.config.SecurityConfig;
import com.ramiaka.grooming.shared.security.handler.ProblemAccessDeniedHandler;
import com.ramiaka.grooming.shared.security.handler.ProblemAuthenticationEntryPoint;
import com.ramiaka.grooming.shared.web.ApiPaths;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = SystemController.class)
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
class SystemControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void pingReturnsOkWithoutAuthentication() throws Exception {
        mockMvc.perform(get(ApiPaths.SYSTEM_PING).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("ok"));
    }
}

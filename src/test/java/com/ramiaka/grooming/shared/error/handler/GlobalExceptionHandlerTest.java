package com.ramiaka.grooming.shared.error.handler;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ramiaka.grooming.shared.error.exception.InvalidRequestException;
import com.ramiaka.grooming.shared.error.mapper.ConstraintErrorMapper;
import com.ramiaka.grooming.shared.security.CurrentUser;
import com.ramiaka.grooming.shared.security.SecurityProperties;
import com.ramiaka.grooming.shared.security.config.JwtConfig;
import com.ramiaka.grooming.shared.security.config.SecurityConfig;
import com.ramiaka.grooming.shared.security.handler.ProblemAccessDeniedHandler;
import com.ramiaka.grooming.shared.security.handler.ProblemAuthenticationEntryPoint;
import com.ramiaka.grooming.shared.web.ListStatus;
import com.ramiaka.grooming.shared.web.SearchTerm;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = GlobalExceptionHandlerTest.ProbeController.class)
@Import({
    GlobalExceptionHandlerTest.ProbeController.class,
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
class GlobalExceptionHandlerTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void typeMismatchReturnsValidationProblemNamingTheParameter_CA15() throws Exception {
        mockMvc.perform(get("/api/v1/probe/typed").param("clientId", "abc").with(jwt()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(jsonPath("$.errors[0].field").value("clientId"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID_FORMAT"));
    }

    @Test
    void unknownEnumValueReturnsValidationProblemNamingTheParameter_CA15() throws Exception {
        mockMvc.perform(get("/api/v1/probe/typed").param("status", "BOGUS").with(jwt()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("status"));
    }

    @Test
    void parameterConstraintViolationReturnsValidationProblem_CA15() throws Exception {
        mockMvc.perform(get("/api/v1/probe/validated")
                        .param("limit", "1000")
                        .param("name", "x")
                        .with(jwt()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors[?(@.field=='limit')].code").value("INVALID_LENGTH"))
                .andExpect(jsonPath("$.errors[?(@.field=='name')].code").value("INVALID_LENGTH"));
    }

    @Test
    void searchTermViolationCarriesFieldErrors_CA6() throws Exception {
        mockMvc.perform(get("/api/v1/probe/search").param("q", "a").with(jwt()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("q"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID_LENGTH"));
    }

    @Test
    void validRequestPasses() throws Exception {
        mockMvc.perform(get("/api/v1/probe/validated")
                        .param("limit", "5")
                        .param("name", "ok")
                        .with(jwt()))
                .andExpect(status().isOk());
    }

    @RestController
    static class ProbeController {

        @GetMapping("/api/v1/probe/typed")
        String typed(
                @RequestParam(required = false) @Nullable Long clientId,
                @RequestParam(required = false) @Nullable ListStatus status) {
            return "ok";
        }

        @GetMapping("/api/v1/probe/validated")
        String validated(
                @RequestParam @Min(1) @Max(100) int limit, @RequestParam @Size(min = 2, max = 10) String name) {
            return "ok";
        }

        @GetMapping("/api/v1/probe/search")
        String search(@RequestParam(required = false) @Nullable String q) {
            if (SearchTerm.parse(q) == null) {
                throw new InvalidRequestException("q", "REQUIRED", "obligatorio");
            }
            return "ok";
        }
    }
}

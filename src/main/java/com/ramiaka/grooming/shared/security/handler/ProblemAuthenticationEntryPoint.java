package com.ramiaka.grooming.shared.security.handler;

import com.ramiaka.grooming.shared.error.Problems;
import com.ramiaka.grooming.shared.error.enums.CommonError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final JsonMapper jsonMapper;

    public ProblemAuthenticationEntryPoint(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        var error = isExpired(exception) ? CommonError.TOKEN_EXPIRED : CommonError.UNAUTHORIZED;
        var problem = Problems.of(error);
        problem.setInstance(URI.create(request.getRequestURI()));
        response.setStatus(error.status().value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), problem);
    }

    private static boolean isExpired(AuthenticationException exception) {
        if (exception instanceof InvalidBearerTokenException) {
            var cause = exception.getCause();
            if (cause != null
                    && cause.getMessage() != null
                    && cause.getMessage().toLowerCase().contains("expired")) {
                return true;
            }
        }
        if (exception instanceof OAuth2AuthenticationException oauth) {
            var code = oauth.getError().getErrorCode();
            return OAuth2ErrorCodes.INVALID_TOKEN.equals(code)
                    && oauth.getError().getDescription() != null
                    && oauth.getError().getDescription().toLowerCase().contains("expired");
        }
        return false;
    }
}

package com.ramiaka.grooming.shared.security.handler;

import com.ramiaka.grooming.shared.error.Problems;
import com.ramiaka.grooming.shared.error.enums.CommonError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ProblemAccessDeniedHandler implements AccessDeniedHandler {

    private final JsonMapper jsonMapper;

    public ProblemAccessDeniedHandler(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void handle(
            HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException)
            throws IOException {
        var problem = Problems.of(CommonError.FORBIDDEN);
        problem.setInstance(URI.create(request.getRequestURI()));
        response.setStatus(CommonError.FORBIDDEN.status().value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), problem);
    }
}

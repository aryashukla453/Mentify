package com.mentify.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mentify.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/** Unauthenticated request: JSON 401 for /api/**, redirect to the login page for pages. */
@Component
public class RestAwareEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    public RestAwareEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        if (isApi(request)) {
            writeJson(objectMapper, response, HttpStatus.UNAUTHORIZED, "Authentication required", request);
        } else {
            response.sendRedirect(request.getContextPath() + "/login");
        }
    }

    static boolean isApi(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return path.startsWith("/api/");
    }

    static void writeJson(ObjectMapper mapper, HttpServletResponse response, HttpStatus status,
                          String message, HttpServletRequest request) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        mapper.writeValue(response.getWriter(), new ApiError(Instant.now(), status.value(),
                status.getReasonPhrase(), message, request.getRequestURI(), null));
    }
}

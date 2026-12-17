package com.restosuite.shared.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Actively forbids passing bearer tokens or session credentials in URL query parameters
 * to prevent leakage via browser history, server logs, or Referer headers.
 */
@Component
public class UrlTokenRejectionFilter extends OncePerRequestFilter {

    private static final Set<String> FORBIDDEN_QUERY_PARAMS = Set.of("token", "access_token", "jwt", "bearer");

    private final ObjectMapper objectMapper;

    public UrlTokenRejectionFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        for (String paramName : request.getParameterMap().keySet()) {
            if (FORBIDDEN_QUERY_PARAMS.contains(paramName.toLowerCase(Locale.ROOT))) {
                ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                        HttpStatus.BAD_REQUEST,
                        "Tokens must never be sent in URL query parameters");
                problem.setType(URI.create("https://restosuite.pe/errors/token-in-url-forbidden"));
                problem.setTitle("Bad Request");
                problem.setProperty("errorCode", "token-in-url-forbidden");
                response.setStatus(HttpStatus.BAD_REQUEST.value());
                response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
                objectMapper.writeValue(response.getWriter(), problem);
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}

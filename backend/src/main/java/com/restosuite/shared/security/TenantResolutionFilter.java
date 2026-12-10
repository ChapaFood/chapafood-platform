package com.restosuite.shared.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restosuite.shared.tenancy.SchemaNameValidator;
import com.restosuite.shared.tenancy.TenantContext;
import com.restosuite.shared.tenancy.TenantRequestExtractor;
import com.restosuite.shared.tenancy.TenantScope;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class TenantResolutionFilter extends OncePerRequestFilter {

    private final TenantRequestExtractor requestExtractor;
    private final ObjectMapper objectMapper;

    public TenantResolutionFilter(TenantRequestExtractor requestExtractor, ObjectMapper objectMapper) {
        this.requestExtractor = requestExtractor;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth instanceof JwtAuthenticationToken jwtAuth) {
                Jwt jwt = jwtAuth.getToken();
                UUID tenantId = UUID.fromString(jwt.getClaimAsString("tenant_id"));
                String tenantSlug = SchemaNameValidator.normalizeSlug(jwt.getClaimAsString("tenant_slug"));
                String tenantSchema = SchemaNameValidator.requireValidSchema(jwt.getClaimAsString("tenant_schema"));

                Optional<String> requestedSlug = safeExtractSlug(request);
                if (requestedSlug.isPresent() && !requestedSlug.get().equals(tenantSlug)) {
                    writeForbidden(response, "Tenant header or subdomain does not match authenticated token");
                    return;
                }

                TenantContext.set(new TenantScope(tenantId, tenantSlug, tenantSchema));
                MDC.put("tenantSlug", tenantSlug);
                MDC.put("actorId", jwt.getSubject());
            }
            filterChain.doFilter(request, response);
        } catch (IllegalArgumentException ex) {
            writeForbidden(response, "Invalid tenant identifier");
        } finally {
            TenantContext.clear();
            MDC.remove("tenantSlug");
            MDC.remove("actorId");
        }
    }

    private Optional<String> safeExtractSlug(HttpServletRequest request) {
        return requestExtractor.extractRequestedSlug(request);
    }

    private void writeForbidden(HttpServletResponse response, String detail) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, detail);
        problem.setType(URI.create("https://restosuite.pe/errors/tenant-mismatch"));
        problem.setTitle("Forbidden");
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), problem);
    }
}

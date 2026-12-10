package com.restosuite.shared.tenancy;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class TenantRequestExtractor {

    public static final String TENANT_HEADER = "X-Tenant-Slug";
    private static final Set<String> RESERVED_SUBDOMAINS = Set.of("www", "api", "admin", "localhost");

    public Optional<String> extractRequestedSlug(HttpServletRequest request) {
        String headerSlug = request.getHeader(TENANT_HEADER);
        if (headerSlug != null && !headerSlug.isBlank()) {
            return Optional.of(SchemaNameValidator.normalizeSlug(headerSlug));
        }
        return extractSubdomainSlug(request.getServerName());
    }

    public Optional<String> extractSubdomainSlug(String host) {
        if (host == null || host.isBlank()) {
            return Optional.empty();
        }
        String cleanHost = host.toLowerCase(Locale.ROOT).trim();
        if (isIpLiteral(cleanHost) || "localhost".equals(cleanHost) || "backend".equals(cleanHost)) {
            return Optional.empty();
        }
        String[] labels = cleanHost.split("\\.");
        if (labels.length >= 2 && "localhost".equals(labels[labels.length - 1])) {
            return validSubdomain(labels[0]);
        }
        if (labels.length >= 3) {
            return validSubdomain(labels[0]);
        }
        return Optional.empty();
    }

    private Optional<String> validSubdomain(String candidate) {
        if (RESERVED_SUBDOMAINS.contains(candidate)) {
            return Optional.empty();
        }
        return Optional.of(SchemaNameValidator.normalizeSlug(candidate));
    }

    private boolean isIpLiteral(String host) {
        return host.contains(":") || host.matches("^\\d{1,3}(\\.\\d{1,3}){3}$");
    }
}

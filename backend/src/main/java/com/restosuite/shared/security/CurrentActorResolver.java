package com.restosuite.shared.security;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class CurrentActorResolver {

    public AuthenticatedActor requireCurrentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)) {
            throw new IllegalStateException("Authenticated JWT principal is required");
        }
        Jwt jwt = jwtAuth.getToken();
        List<String> permissionList = jwt.getClaimAsStringList("permissions");
        Set<String> permissions = permissionList != null ? Set.copyOf(permissionList) : Set.of();
        Number tokenVersion = jwt.getClaim("token_version");
        return new AuthenticatedActor(
                UUID.fromString(jwt.getSubject()),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("role"),
                permissions,
                UUID.fromString(jwt.getClaimAsString("tenant_id")),
                jwt.getClaimAsString("tenant_slug"),
                jwt.getClaimAsString("tenant_schema"),
                DeviceType.valueOf(jwt.getClaimAsString("device_type")),
                jwt.getClaimAsString("device_fingerprint"),
                tokenVersion != null ? tokenVersion.longValue() : 0L);
    }
}

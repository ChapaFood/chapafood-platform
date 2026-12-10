package com.restosuite.shared.security;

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
        return new AuthenticatedActor(
                UUID.fromString(jwt.getSubject()),
                jwt.getClaimAsString("email"),
                Role.valueOf(jwt.getClaimAsString("role")),
                UUID.fromString(jwt.getClaimAsString("tenant_id")),
                jwt.getClaimAsString("tenant_slug"),
                jwt.getClaimAsString("tenant_schema"),
                DeviceType.valueOf(jwt.getClaimAsString("device_type")),
                jwt.getClaimAsString("device_fingerprint"));
    }
}

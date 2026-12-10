package com.restosuite.identidadusuarios.infrastructure.security;

import com.restosuite.identidadusuarios.domain.port.out.TokenIssuerPort;
import com.restosuite.shared.security.JwtKeyProperties;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenIssuerAdapter implements TokenIssuerPort {

    private final JwtEncoder jwtEncoder;
    private final JwtKeyProperties properties;

    public JwtTokenIssuerAdapter(JwtEncoder jwtEncoder, JwtKeyProperties properties) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
    }

    @Override
    public IssuedToken issueToken(TokenIssueCommand command) {
        long ttlSeconds = resolveTtlSeconds(command);
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(ttlSeconds);

        JwtClaimsSet.Builder claimsBuilder = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(command.userId().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .id(UUID.randomUUID().toString())
                .claim("email", command.email())
                .claim("full_name", command.fullName())
                .claim("role", command.roleCode())
                .claim("permissions", command.permissions())
                .claim("token_version", command.tokenVersion())
                .claim("tenant_id", command.tenantId().toString())
                .claim("tenant_slug", command.tenantSlug())
                .claim("tenant_schema", command.tenantSchema())
                .claim("device_type", command.deviceType().name());

        if (command.deviceFingerprint() != null && !command.deviceFingerprint().isBlank()) {
            claimsBuilder.claim("device_fingerprint", command.deviceFingerprint());
        }

        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        String tokenValue = jwtEncoder.encode(JwtEncoderParameters.from(header, claimsBuilder.build()))
                .getTokenValue();
        return new IssuedToken(tokenValue, ttlSeconds);
    }

    private long resolveTtlSeconds(TokenIssueCommand command) {
        if (command.deviceType().isFixedTerminal()) {
            return properties.fixedDeviceTtlSeconds();
        }
        if (command.administrativeRole()) {
            return properties.adminTtlSeconds();
        }
        return properties.operatorTtlSeconds();
    }
}

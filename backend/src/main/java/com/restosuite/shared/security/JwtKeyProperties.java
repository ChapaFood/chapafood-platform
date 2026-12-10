package com.restosuite.shared.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "restosuite.security.jwt")
public record JwtKeyProperties(
        String issuer,
        long adminTtlSeconds,
        long operatorTtlSeconds,
        long fixedDeviceTtlSeconds,
        String publicKeyPem,
        String privateKeyPem) {

    public JwtKeyProperties {
        if (issuer == null || issuer.isBlank()) {
            issuer = "https://restosuite.pe";
        }
        if (adminTtlSeconds <= 0) {
            adminTtlSeconds = 900;
        }
        if (operatorTtlSeconds <= 0) {
            operatorTtlSeconds = 3600;
        }
        if (fixedDeviceTtlSeconds <= 0) {
            fixedDeviceTtlSeconds = 43200;
        }
    }
}

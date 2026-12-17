package com.restosuite.shared.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "restosuite.security.otp")
public record OtpProperties(
        long ttlSeconds,
        int maxAttempts,
        int maxFailedLoginAttempts,
        long lockoutMinutes,
        String hmacSecret,
        String fromEmail) {

    public OtpProperties {
        if (ttlSeconds <= 0) {
            ttlSeconds = 300;
        }
        if (maxAttempts <= 0) {
            maxAttempts = 5;
        }
        if (maxFailedLoginAttempts <= 0) {
            maxFailedLoginAttempts = 5;
        }
        if (lockoutMinutes <= 0) {
            lockoutMinutes = 15;
        }
        if (fromEmail == null || fromEmail.isBlank()) {
            fromEmail = "no-reply@chapafood.local";
        }
    }
}

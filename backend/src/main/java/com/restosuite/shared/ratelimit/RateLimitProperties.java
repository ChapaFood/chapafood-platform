package com.restosuite.shared.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "restosuite.security.rate-limit")
public record RateLimitProperties(
        boolean enabled,
        long authRequestsPerMinute,
        long registrationRequestsPerMinute) {

    public RateLimitProperties {
        if (authRequestsPerMinute <= 0) {
            authRequestsPerMinute = 20;
        }
        if (registrationRequestsPerMinute <= 0) {
            registrationRequestsPerMinute = 10;
        }
    }
}

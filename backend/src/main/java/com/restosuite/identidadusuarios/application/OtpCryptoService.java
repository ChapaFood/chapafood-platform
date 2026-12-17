package com.restosuite.identidadusuarios.application;

import com.restosuite.shared.security.OtpProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class OtpCryptoService {

    private static final Logger log = LoggerFactory.getLogger(OtpCryptoService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final byte[] hmacKeyBytes;

    public OtpCryptoService(OtpProperties otpProperties, Environment environment) {
        this.hmacKeyBytes = resolveSecret(otpProperties.hmacSecret(), environment);
    }

    public String generateSixDigitCode() {
        int value = SECURE_RANDOM.nextInt(1_000_000);
        return String.format("%06d", value);
    }

    public String hashCode(UUID challengeId, String code) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(hmacKeyBytes, HMAC_ALGORITHM));
            byte[] payload = (challengeId.toString() + ":" + code).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(mac.doFinal(payload));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute OTP HMAC", ex);
        }
    }

    public boolean verifyCode(UUID challengeId, String candidateCode, String expectedHash) {
        if (candidateCode == null || expectedHash == null) {
            return false;
        }
        String candidateHash = hashCode(challengeId, candidateCode.trim());
        return MessageDigest.isEqual(
                candidateHash.getBytes(StandardCharsets.UTF_8),
                expectedHash.getBytes(StandardCharsets.UTF_8));
    }

    public String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) {
            return "***" + (atIndex >= 0 ? email.substring(atIndex) : "");
        }
        return email.charAt(0) + "***" + email.substring(atIndex);
    }

    private byte[] resolveSecret(String configuredSecret, Environment environment) {
        if (configuredSecret != null && !configuredSecret.isBlank()) {
            return configuredSecret.getBytes(StandardCharsets.UTF_8);
        }
        boolean prodProfile = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (prodProfile) {
            throw new IllegalStateException("Production profile requires explicit OTP_HMAC_SECRET");
        }
        log.warn("No OTP_HMAC_SECRET configured; generating ephemeral 256-bit HMAC key for non-production runtime");
        byte[] randomKey = new byte[32];
        SECURE_RANDOM.nextBytes(randomKey);
        return randomKey;
    }
}

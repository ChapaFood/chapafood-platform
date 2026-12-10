package com.restosuite.shared.security;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration
public class JwtCryptoConfig {

    private static final Logger log = LoggerFactory.getLogger(JwtCryptoConfig.class);

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public RSAKey rsaJwk(JwtKeyProperties props, Environment environment) {
        KeyPair keyPair = resolveKeyPair(props, environment);
        return new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                .privateKey((RSAPrivateKey) keyPair.getPrivate())
                .keyID("restosuite-" + UUID.randomUUID())
                .build();
    }

    @Bean
    public JWKSource<SecurityContext> jwkSource(RSAKey rsaKey) {
        return new ImmutableJWKSet<>(new JWKSet(rsaKey));
    }

    @Bean
    public JwtEncoder jwtEncoder(JWKSource<SecurityContext> jwkSource) {
        return new NimbusJwtEncoder(jwkSource);
    }

    @Bean
    public JwtDecoder jwtDecoder(RSAKey rsaKey, JwtKeyProperties props) throws Exception {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(rsaKey.toRSAPublicKey()).build();
        OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(props.issuer());
        OAuth2TokenValidator<Jwt> tenantClaimsValidator = new RequiredTenantClaimsValidator();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(withIssuer, tenantClaimsValidator));
        return decoder;
    }

    private KeyPair resolveKeyPair(JwtKeyProperties props, Environment environment) {
        boolean hasConfiguredKeys = props.publicKeyPem() != null
                && !props.publicKeyPem().isBlank()
                && props.privateKeyPem() != null
                && !props.privateKeyPem().isBlank();
        if (hasConfiguredKeys) {
            return parsePemKeyPair(props.publicKeyPem(), props.privateKeyPem());
        }
        boolean prodProfile = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (prodProfile) {
            throw new IllegalStateException(
                    "Production profile requires explicit JWT_PUBLIC_KEY_PEM and JWT_PRIVATE_KEY_PEM secrets");
        }
        log.warn("No JWT RSA keys configured; generating ephemeral RSA-2048 keypair for non-production runtime");
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate RSA keypair", ex);
        }
    }

    private KeyPair parsePemKeyPair(String publicPem, String privatePem) {
        try {
            byte[] pubBytes = decodePem(publicPem, "PUBLIC KEY");
            byte[] privBytes = decodePem(privatePem, "PRIVATE KEY");
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return new KeyPair(
                    keyFactory.generatePublic(new X509EncodedKeySpec(pubBytes)),
                    keyFactory.generatePrivate(new PKCS8EncodedKeySpec(privBytes)));
        } catch (Exception ex) {
            throw new IllegalStateException("Invalid RSA PEM key configuration", ex);
        }
    }

    private byte[] decodePem(String pem, String marker) {
        String normalized = pem
                .replace("\\n", "\n")
                .replace("-----BEGIN " + marker + "-----", "")
                .replace("-----END " + marker + "-----", "")
                .replaceAll("\\s+", "");
        return Base64.getDecoder().decode(normalized);
    }

    static class RequiredTenantClaimsValidator implements OAuth2TokenValidator<Jwt> {

        private static final OAuth2Error INVALID_TENANT_CLAIMS = new OAuth2Error(
                "invalid_token", "Token is missing required multi-tenant, role, or device binding claims", null);

        @Override
        public OAuth2TokenValidatorResult validate(Jwt token) {
            String role = token.getClaimAsString("role");
            List<String> permissions = token.getClaimAsStringList("permissions");
            Number tokenVersion = token.getClaim("token_version");

            if (isBlank(token.getSubject())
                    || isBlank(token.getClaimAsString("tenant_id"))
                    || isBlank(token.getClaimAsString("tenant_slug"))
                    || isBlank(token.getClaimAsString("tenant_schema"))
                    || !SystemRoles.isValidCode(role)
                    || permissions == null
                    || tokenVersion == null
                    || tokenVersion.longValue() < 1
                    || isBlank(token.getClaimAsString("device_type"))) {
                return OAuth2TokenValidatorResult.failure(INVALID_TENANT_CLAIMS);
            }
            DeviceType deviceType;
            try {
                deviceType = DeviceType.valueOf(token.getClaimAsString("device_type"));
            } catch (IllegalArgumentException ex) {
                return OAuth2TokenValidatorResult.failure(INVALID_TENANT_CLAIMS);
            }
            if (deviceType.isFixedTerminal() && isBlank(token.getClaimAsString("device_fingerprint"))) {
                return OAuth2TokenValidatorResult.failure(INVALID_TENANT_CLAIMS);
            }
            return OAuth2TokenValidatorResult.success();
        }

        private boolean isBlank(String value) {
            return value == null || value.isBlank();
        }
    }
}

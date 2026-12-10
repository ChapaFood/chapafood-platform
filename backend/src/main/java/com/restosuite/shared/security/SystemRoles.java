package com.restosuite.shared.security;

import java.util.Locale;
import java.util.regex.Pattern;

public final class SystemRoles {

    public static final String GERENTE = "GERENTE";
    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String CAJERO = "CAJERO";
    public static final String MOZO = "MOZO";

    private static final Pattern ROLE_CODE_PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]{1,39}$");

    private SystemRoles() {
    }

    public static String normalizeCode(String rawCode) {
        if (rawCode == null) {
            throw new IllegalArgumentException("Role code must not be null");
        }
        String normalized = rawCode.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if (!ROLE_CODE_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Role code must start with A-Z and use only A-Z, 0-9, or _ (2-40 chars)");
        }
        return normalized;
    }

    public static boolean isValidCode(String rawCode) {
        return rawCode != null && ROLE_CODE_PATTERN.matcher(rawCode).matches();
    }
}

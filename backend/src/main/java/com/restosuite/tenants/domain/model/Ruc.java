package com.restosuite.tenants.domain.model;

import com.restosuite.shared.web.DomainException;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

public record Ruc(String value) {

    private static final Pattern RUC_PATTERN = Pattern.compile("^(10|15|17|20)\\d{9}$");
    private static final int[] WEIGHTS = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    public Ruc {
        if (value == null || !RUC_PATTERN.matcher(value.trim()).matches()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "invalid-ruc", "RUC must have 11 valid digits");
        }
        String normalized = value.trim();
        if (!hasValidSunatCheckDigit(normalized)) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "invalid-ruc-checksum",
                    "RUC check digit is invalid according to SUNAT");
        }
        value = normalized;
    }

    private static boolean hasValidSunatCheckDigit(String ruc) {
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            int digit = Character.getNumericValue(ruc.charAt(i));
            sum += digit * WEIGHTS[i];
        }
        int expected = 11 - (sum % 11);
        if (expected == 10) {
            expected = 0;
        } else if (expected == 11) {
            expected = 1;
        }
        int actual = Character.getNumericValue(ruc.charAt(10));
        return expected == actual;
    }
}

package com.restosuite.pagos.domain.port.out;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Outbound port for BCRP interoperable QR checkout (Yape / Plin / digital wallets)
 * as a low-cost alternative to physical POS terminals.
 */
public interface InteroperableQrPaymentPort {

    QrPaymentIntentResult createQrIntent(CreateQrIntentCommand command);

    QrPaymentStatusResult queryStatus(UUID tenantId, String providerIntentId);

    record CreateQrIntentCommand(
            UUID tenantId,
            UUID orderId,
            BigDecimal amountPen,
            String concept,
            Instant expiresAt) {
    }

    record QrPaymentIntentResult(
            String providerIntentId,
            String emvQrPayload,
            Instant expiresAt) {
    }

    record QrPaymentStatusResult(
            String providerIntentId,
            String status,
            String walletNetwork,
            Instant confirmedAt) {
    }
}

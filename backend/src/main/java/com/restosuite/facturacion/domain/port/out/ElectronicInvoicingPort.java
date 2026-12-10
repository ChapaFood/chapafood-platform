package com.restosuite.facturacion.domain.port.out;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Outbound port to delegate SUNAT electronic invoicing (Boleta / Factura / Nota de Crédito)
 * to an authorized OSE/PSE provider (e.g. Nubefact, Bizlinks) without coupling core domain
 * logic to a specific vendor SDK or API format.
 */
public interface ElectronicInvoicingPort {

    ElectronicReceiptResult emit(ElectronicReceiptCommand command);

    enum ReceiptType {
        BOLETA,
        FACTURA,
        NOTA_CREDITO
    }

    record ElectronicReceiptItem(
            String description,
            BigDecimal quantity,
            BigDecimal unitPriceWithIgv,
            BigDecimal lineTotalWithIgv) {
    }

    record ElectronicReceiptCommand(
            UUID tenantId,
            UUID saleId,
            ReceiptType receiptType,
            String customerDocumentType,
            String customerDocumentNumber,
            String customerName,
            String currency,
            BigDecimal totalAmount,
            List<ElectronicReceiptItem> items) {
    }

    record ElectronicReceiptResult(
            String providerName,
            String externalDocumentId,
            String seriesAndNumber,
            String sunatStatus,
            String pdfUrl,
            String xmlHash) {
    }
}

package com.portfolio.erpqwen.computerpartsshop.customer;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Read models returned by the customers API. */
public final class CustomerDtos {

    private CustomerDtos() {
    }

    /** Customer with sales totals; used for the list and as the detail header. */
    public record CustomerSummary(
            long id,
            String customerNumber,
            String customerType,
            String name,
            String contactName,
            String email,
            String phone,
            String city,
            String country,
            String vatNumber,
            Instant createdAt,
            long invoiceCount,
            BigDecimal totalGross,
            BigDecimal openGross,
            LocalDate lastInvoiceDate) {
    }

    public record CustomerInvoice(
            long id,
            String invoiceNumber,
            LocalDate invoiceDate,
            String status,
            String paymentMethod,
            int lineCount,
            int units,
            BigDecimal totalNet,
            BigDecimal totalGross) {
    }

    /** One product the customer has bought, summed over all invoices. */
    public record CustomerProduct(
            long productId,
            String sku,
            String name,
            String categoryName,
            long quantity,
            BigDecimal totalGross,
            LocalDate lastBought,
            long invoiceCount) {
    }
}

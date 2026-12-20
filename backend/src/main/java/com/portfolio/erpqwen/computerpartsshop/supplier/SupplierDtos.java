package com.portfolio.erpqwen.computerpartsshop.supplier;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Read models returned by the suppliers API. */
public final class SupplierDtos {

    private SupplierDtos() {
    }

    /** Supplier with purchase totals; used for the list and as the detail header. */
    public record SupplierSummary(
            long id,
            String name,
            String contactName,
            String email,
            String phone,
            String city,
            String country,
            Instant createdAt,
            long deliveryCount,
            BigDecimal totalCost,
            LocalDate lastDeliveryDate,
            long defaultForProducts) {
    }

    public record SupplierDelivery(
            long id,
            String deliveryNumber,
            LocalDate deliveryDate,
            String supplierReference,
            String receivedBy,
            int lineCount,
            int units,
            BigDecimal totalCost) {
    }

    /** A product this supplier has delivered, summed over all its deliveries. */
    public record SupplierProduct(
            long productId,
            String sku,
            String name,
            String categoryName,
            long unitsDelivered,
            BigDecimal lastUnitCost,
            LocalDate lastDelivered,
            int stockOnHand,
            boolean defaultSupplier) {
    }
}

package com.portfolio.erpqwen.computerpartsshop.product;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

/** Read models returned by the products API. */
public final class ProductDtos {

    private ProductDtos() {
    }

    public record CategoryItem(long id, String code, String name, long productCount) {
    }

    public record ProductListItem(
            long id,
            String sku,
            String name,
            String brand,
            String categoryCode,
            String categoryName,
            BigDecimal price,
            int stockOnHand,
            int reorderLevel,
            boolean lowStock,
            boolean prebuilt,
            boolean active,
            Map<String, Object> attributes) {
    }

    public record SupplierRef(long id, String name) {
    }

    public record ProductDetail(
            long id,
            String sku,
            String name,
            String brand,
            String categoryCode,
            String categoryName,
            String description,
            BigDecimal price,
            int stockOnHand,
            int reorderLevel,
            boolean lowStock,
            boolean prebuilt,
            boolean active,
            Map<String, Object> attributes,
            SupplierRef defaultSupplier,
            BigDecimal lastUnitCost,
            LocalDate lastDeliveryDate,
            LocalDate lastSaleDate,
            long unitsSoldLast12Months,
            Instant createdAt) {
    }

    /** One line of a supplier delivery that contained this product. */
    public record ProductDelivery(
            long deliveryId,
            String deliveryNumber,
            LocalDate deliveryDate,
            long supplierId,
            String supplierName,
            String supplierReference,
            int quantity,
            BigDecimal unitCost) {
    }

    /** One sales invoice line for this product. */
    public record ProductSale(
            long invoiceId,
            String invoiceNumber,
            LocalDate invoiceDate,
            long customerId,
            String customerName,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal discountPct,
            BigDecimal lineTotal) {
    }

    /** A product linked through the bill of materials: a part of a pre-built PC, or a pre-built PC using a part. */
    public record BomLink(
            long productId,
            String sku,
            String name,
            String categoryCode,
            String categoryName,
            int quantity,
            BigDecimal price,
            int stockOnHand) {
    }
}

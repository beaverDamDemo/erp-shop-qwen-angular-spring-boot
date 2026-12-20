package com.portfolio.erpqwen.computerpartsshop.stock;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The stock ledger: every change of stock, with the document that caused it. Read only. */
@RestController
@RequestMapping("/api/stock-movements")
public class StockMovementController {

    /**
     * One movement. {@code referenceLabel} is the invoice or delivery number, or for an assembly the
     * pre-built PC's name; {@code referenceId} points at that invoice, delivery or product.
     */
    public record StockMovement(
            long id,
            Instant movedAt,
            long productId,
            String sku,
            String productName,
            String movementType,
            int quantity,
            int stockAfter,
            String referenceType,
            Long referenceId,
            String referenceLabel,
            String note) {
    }

    private final JdbcClient jdbc;

    StockMovementController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** All movements, newest first; with {@code productId} only that product's. */
    @GetMapping
    public List<StockMovement> list(@RequestParam(required = false) Long productId) {
        String where = productId == null ? "" : " WHERE m.product_id = :productId";
        var spec = jdbc.sql("""
                SELECT m.id, m.moved_at, m.movement_type, m.quantity, m.stock_after,
                       m.reference_type, m.reference_id, m.note,
                       p.id AS product_id, p.sku, p.name AS product_name,
                       CASE m.reference_type
                           WHEN 'SALES_INVOICE' THEN i.invoice_number
                           WHEN 'SUPPLIER_DELIVERY' THEN d.delivery_number
                           WHEN 'ASSEMBLY' THEN pc.name
                       END AS reference_label
                FROM stock_movement m
                JOIN product p ON p.id = m.product_id
                LEFT JOIN sales_invoice i ON m.reference_type = 'SALES_INVOICE' AND i.id = m.reference_id
                LEFT JOIN supplier_delivery d ON m.reference_type = 'SUPPLIER_DELIVERY' AND d.id = m.reference_id
                LEFT JOIN product pc ON m.reference_type = 'ASSEMBLY' AND pc.id = m.reference_id
                """ + where + " ORDER BY m.moved_at DESC, m.id DESC");
        if (productId != null) {
            spec = spec.param("productId", productId);
        }
        return spec.query((rs, n) -> new StockMovement(
                        rs.getLong("id"),
                        rs.getTimestamp("moved_at").toInstant(),
                        rs.getLong("product_id"),
                        rs.getString("sku"),
                        rs.getString("product_name"),
                        rs.getString("movement_type"),
                        rs.getInt("quantity"),
                        rs.getInt("stock_after"),
                        rs.getString("reference_type"),
                        rs.getObject("reference_id", Long.class),
                        rs.getString("reference_label"),
                        rs.getString("note")))
                .list();
    }
}

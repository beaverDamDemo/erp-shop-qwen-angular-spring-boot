package com.portfolio.erpqwen.computerpartsshop.delivery;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Supplier deliveries (goods received): list, detail with lines, and receiving a new delivery. */
@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {

    public record DeliverySummary(
            long id,
            String deliveryNumber,
            LocalDate deliveryDate,
            long supplierId,
            String supplierName,
            String supplierReference,
            String receivedBy,
            int lineCount,
            int units,
            BigDecimal totalCost,
            Instant createdAt) {
    }

    public record DeliveryLine(
            int lineNo,
            long productId,
            String sku,
            String productName,
            String categoryName,
            int quantity,
            BigDecimal unitCost,
            BigDecimal lineCost) {
    }

    public record DeliveryDetail(DeliverySummary delivery, List<DeliveryLine> lines) {
    }

    private static final String SUMMARY_SQL = """
            SELECT d.id, d.delivery_number, d.delivery_date, d.supplier_reference, d.received_by, d.created_at,
                   s.id AS supplier_id, s.name AS supplier_name,
                   (SELECT count(*) FROM supplier_delivery_line l WHERE l.delivery_id = d.id) AS line_count,
                   (SELECT coalesce(sum(l.quantity), 0) FROM supplier_delivery_line l WHERE l.delivery_id = d.id) AS units,
                   (SELECT coalesce(sum(l.quantity * l.unit_cost), 0) FROM supplier_delivery_line l
                     WHERE l.delivery_id = d.id) AS total_cost
            FROM supplier_delivery d
            JOIN supplier s ON s.id = d.supplier_id
            """;

    private final JdbcClient jdbc;
    private final ReceiveDeliveryService receiving;

    DeliveryController(JdbcClient jdbc, ReceiveDeliveryService receiving) {
        this.jdbc = jdbc;
        this.receiving = receiving;
    }

    /** Receives goods: saves the delivery and raises stock. Answers 400 with a readable message if invalid. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReceiveDeliveryService.Received receive(@RequestBody ReceiveDeliveryService.ReceiveRequest request,
            Authentication user) {
        return receiving.receive(request, user.getName());
    }

    @GetMapping
    public List<DeliverySummary> list() {
        return jdbc.sql(SUMMARY_SQL + " ORDER BY d.delivery_date DESC, d.id DESC")
                .query((rs, n) -> summary(rs))
                .list();
    }

    @GetMapping("/{id}")
    public DeliveryDetail detail(@PathVariable long id) {
        DeliverySummary delivery = jdbc.sql(SUMMARY_SQL + " WHERE d.id = :id")
                .param("id", id)
                .query((rs, n) -> summary(rs))
                .optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery " + id + " not found"));
        List<DeliveryLine> lines = jdbc.sql("""
                SELECT l.line_no, p.id AS product_id, p.sku, p.name, c.name AS category_name,
                       l.quantity, l.unit_cost, l.quantity * l.unit_cost AS line_cost
                FROM supplier_delivery_line l
                JOIN product p ON p.id = l.product_id
                JOIN category c ON c.id = p.category_id
                WHERE l.delivery_id = :id
                ORDER BY l.line_no
                """)
                .param("id", id)
                .query((rs, n) -> new DeliveryLine(
                        rs.getInt("line_no"),
                        rs.getLong("product_id"),
                        rs.getString("sku"),
                        rs.getString("name"),
                        rs.getString("category_name"),
                        rs.getInt("quantity"),
                        rs.getBigDecimal("unit_cost"),
                        rs.getBigDecimal("line_cost")))
                .list();
        return new DeliveryDetail(delivery, lines);
    }

    private static DeliverySummary summary(ResultSet rs) throws SQLException {
        return new DeliverySummary(
                rs.getLong("id"),
                rs.getString("delivery_number"),
                rs.getObject("delivery_date", LocalDate.class),
                rs.getLong("supplier_id"),
                rs.getString("supplier_name"),
                rs.getString("supplier_reference"),
                rs.getString("received_by"),
                rs.getInt("line_count"),
                rs.getInt("units"),
                rs.getBigDecimal("total_cost"),
                rs.getTimestamp("created_at").toInstant());
    }
}

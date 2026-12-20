package com.portfolio.erpqwen.computerpartsshop.invoice;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Sales invoices: list and detail with lines. Read only. */
@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    public record InvoiceSummary(
            long id,
            String invoiceNumber,
            LocalDate invoiceDate,
            long customerId,
            String customerNumber,
            String customerName,
            String customerType,
            String status,
            String paymentMethod,
            int lineCount,
            int units,
            BigDecimal totalNet,
            BigDecimal totalVat,
            BigDecimal totalGross,
            String createdBy,
            Instant createdAt) {
    }

    public record InvoiceLine(
            int lineNo,
            long productId,
            String sku,
            String productName,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal discountPct,
            BigDecimal lineTotal) {
    }

    public record InvoiceDetail(InvoiceSummary invoice, List<InvoiceLine> lines) {
    }

    private static final String SUMMARY_SQL = """
            SELECT i.id, i.invoice_number, i.invoice_date, i.status, i.payment_method,
                   i.total_net, i.total_vat, i.total_gross, i.created_by, i.created_at,
                   c.id AS customer_id, c.customer_number, c.name AS customer_name, c.customer_type,
                   (SELECT count(*) FROM sales_invoice_line l WHERE l.invoice_id = i.id) AS line_count,
                   (SELECT coalesce(sum(l.quantity), 0) FROM sales_invoice_line l WHERE l.invoice_id = i.id) AS units
            FROM sales_invoice i
            JOIN customer c ON c.id = i.customer_id
            """;

    private final JdbcClient jdbc;

    InvoiceController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<InvoiceSummary> list() {
        return jdbc.sql(SUMMARY_SQL + " ORDER BY i.invoice_date DESC, i.id DESC")
                .query((rs, n) -> summary(rs))
                .list();
    }

    @GetMapping("/{id}")
    public InvoiceDetail detail(@PathVariable long id) {
        InvoiceSummary invoice = jdbc.sql(SUMMARY_SQL + " WHERE i.id = :id")
                .param("id", id)
                .query((rs, n) -> summary(rs))
                .optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice " + id + " not found"));
        List<InvoiceLine> lines = jdbc.sql("""
                SELECT l.line_no, p.id AS product_id, p.sku, p.name, l.quantity, l.unit_price, l.discount_pct, l.line_total
                FROM sales_invoice_line l
                JOIN product p ON p.id = l.product_id
                WHERE l.invoice_id = :id
                ORDER BY l.line_no
                """)
                .param("id", id)
                .query((rs, n) -> new InvoiceLine(
                        rs.getInt("line_no"),
                        rs.getLong("product_id"),
                        rs.getString("sku"),
                        rs.getString("name"),
                        rs.getInt("quantity"),
                        rs.getBigDecimal("unit_price"),
                        rs.getBigDecimal("discount_pct"),
                        rs.getBigDecimal("line_total")))
                .list();
        return new InvoiceDetail(invoice, lines);
    }

    private static InvoiceSummary summary(ResultSet rs) throws SQLException {
        return new InvoiceSummary(
                rs.getLong("id"),
                rs.getString("invoice_number"),
                rs.getObject("invoice_date", LocalDate.class),
                rs.getLong("customer_id"),
                rs.getString("customer_number"),
                rs.getString("customer_name"),
                rs.getString("customer_type"),
                rs.getString("status"),
                rs.getString("payment_method"),
                rs.getInt("line_count"),
                rs.getInt("units"),
                rs.getBigDecimal("total_net"),
                rs.getBigDecimal("total_vat"),
                rs.getBigDecimal("total_gross"),
                rs.getString("created_by"),
                rs.getTimestamp("created_at").toInstant());
    }
}

package com.portfolio.erpqwen.computerpartsshop.overview;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Everything the home overview shows, in one call. "Today" is the server's local date. */
@RestController
public class OverviewController {

    public record SalesFigure(long invoices, long units, BigDecimal gross) {
    }

    public record DailySales(LocalDate date, long invoices, BigDecimal gross) {
    }

    public record LowStockItem(long productId, String sku, String name, String categoryName, int stockOnHand,
            int reorderLevel, Long supplierId, String supplierName) {
    }

    public record RecentInvoice(long id, String invoiceNumber, LocalDate invoiceDate, long customerId,
            String customerName, String status, BigDecimal totalGross) {
    }

    public record RecentDelivery(long id, String deliveryNumber, LocalDate deliveryDate, long supplierId,
            String supplierName, long units, BigDecimal totalCost) {
    }

    public record Overview(
            LocalDate today,
            SalesFigure salesToday,
            SalesFigure salesLast7Days,
            SalesFigure salesPrevious7Days,
            SalesFigure unpaid,
            long lowStockCount,
            List<LowStockItem> lowStock,
            List<DailySales> dailySalesLast30Days,
            List<RecentInvoice> latestInvoices,
            List<RecentDelivery> latestDeliveries) {
    }

    private final JdbcClient jdbc;

    OverviewController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/overview")
    public Overview overview() {
        LocalDate today = LocalDate.now();
        return new Overview(
                today,
                sales(today, today),
                sales(today.minusDays(6), today),
                sales(today.minusDays(13), today.minusDays(7)),
                unpaid(),
                jdbc.sql("SELECT count(*) FROM product WHERE active AND stock_on_hand <= reorder_level")
                        .query(Long.class).single(),
                lowStock(),
                daily(today.minusDays(29), today),
                latestInvoices(),
                latestDeliveries());
    }

    private SalesFigure sales(LocalDate from, LocalDate to) {
        return jdbc.sql("""
                SELECT count(*) AS invoices, coalesce(sum(i.total_gross), 0) AS gross,
                       coalesce(sum((SELECT sum(l.quantity) FROM sales_invoice_line l WHERE l.invoice_id = i.id)), 0) AS units
                FROM sales_invoice i
                WHERE i.invoice_date BETWEEN :from AND :to
                """)
                .param("from", from).param("to", to)
                .query((rs, n) -> new SalesFigure(rs.getLong("invoices"), rs.getLong("units"), rs.getBigDecimal("gross")))
                .single();
    }

    private SalesFigure unpaid() {
        return jdbc.sql("""
                SELECT count(*) AS invoices, coalesce(sum(total_gross), 0) AS gross
                FROM sales_invoice WHERE status = 'OPEN'
                """)
                .query((rs, n) -> new SalesFigure(rs.getLong("invoices"), 0, rs.getBigDecimal("gross")))
                .single();
    }

    /** Low-stock products, emptiest first (relative to their reorder level). */
    private List<LowStockItem> lowStock() {
        return jdbc.sql("""
                SELECT p.id, p.sku, p.name, c.name AS category_name, p.stock_on_hand, p.reorder_level,
                       s.id AS supplier_id, s.name AS supplier_name
                FROM product p
                JOIN category c ON c.id = p.category_id
                LEFT JOIN supplier s ON s.id = p.default_supplier_id
                WHERE p.active AND p.stock_on_hand <= p.reorder_level
                ORDER BY p.stock_on_hand - p.reorder_level, p.stock_on_hand, p.name
                LIMIT 8
                """)
                .query((rs, n) -> new LowStockItem(
                        rs.getLong("id"),
                        rs.getString("sku"),
                        rs.getString("name"),
                        rs.getString("category_name"),
                        rs.getInt("stock_on_hand"),
                        rs.getInt("reorder_level"),
                        rs.getObject("supplier_id", Long.class),
                        rs.getString("supplier_name")))
                .list();
    }

    /** One row per day, days without sales included as zero. */
    private List<DailySales> daily(LocalDate from, LocalDate to) {
        return jdbc.sql("""
                SELECT d::date AS day, count(i.id) AS invoices, coalesce(sum(i.total_gross), 0) AS gross
                FROM generate_series(CAST(:from AS date), CAST(:to AS date), INTERVAL '1 day') d
                LEFT JOIN sales_invoice i ON i.invoice_date = d::date
                GROUP BY d
                ORDER BY d
                """)
                .param("from", from).param("to", to)
                .query((rs, n) -> new DailySales(rs.getObject("day", LocalDate.class), rs.getLong("invoices"),
                        rs.getBigDecimal("gross")))
                .list();
    }

    private List<RecentInvoice> latestInvoices() {
        return jdbc.sql("""
                SELECT i.id, i.invoice_number, i.invoice_date, c.id AS customer_id, c.name AS customer_name,
                       i.status, i.total_gross
                FROM sales_invoice i JOIN customer c ON c.id = i.customer_id
                ORDER BY i.invoice_date DESC, i.id DESC
                LIMIT 6
                """)
                .query((rs, n) -> new RecentInvoice(
                        rs.getLong("id"),
                        rs.getString("invoice_number"),
                        rs.getObject("invoice_date", LocalDate.class),
                        rs.getLong("customer_id"),
                        rs.getString("customer_name"),
                        rs.getString("status"),
                        rs.getBigDecimal("total_gross")))
                .list();
    }

    private List<RecentDelivery> latestDeliveries() {
        return jdbc.sql("""
                SELECT d.id, d.delivery_number, d.delivery_date, s.id AS supplier_id, s.name AS supplier_name,
                       coalesce(sum(l.quantity), 0) AS units, coalesce(sum(l.quantity * l.unit_cost), 0) AS total_cost
                FROM supplier_delivery d
                JOIN supplier s ON s.id = d.supplier_id
                LEFT JOIN supplier_delivery_line l ON l.delivery_id = d.id
                GROUP BY d.id, s.id
                ORDER BY d.delivery_date DESC, d.id DESC
                LIMIT 5
                """)
                .query((rs, n) -> new RecentDelivery(
                        rs.getLong("id"),
                        rs.getString("delivery_number"),
                        rs.getObject("delivery_date", LocalDate.class),
                        rs.getLong("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getLong("units"),
                        rs.getBigDecimal("total_cost")))
                .list();
    }
}

package com.portfolio.erpqwen.computerpartsshop.supplier;

import com.portfolio.erpqwen.computerpartsshop.supplier.SupplierDtos.SupplierDelivery;
import com.portfolio.erpqwen.computerpartsshop.supplier.SupplierDtos.SupplierProduct;
import com.portfolio.erpqwen.computerpartsshop.supplier.SupplierDtos.SupplierSummary;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only SQL for the supplier screens. */
@Repository
public class SupplierQueries {

    // Totals come from subqueries: joining deliveries and products at once would multiply rows.
    private static final String SUMMARY_SQL = """
            SELECT s.id, s.name, s.contact_name, s.email, s.phone, s.city, s.country, s.created_at,
                   (SELECT count(*) FROM supplier_delivery d WHERE d.supplier_id = s.id) AS delivery_count,
                   (SELECT coalesce(sum(dl.quantity * dl.unit_cost), 0)
                      FROM supplier_delivery d JOIN supplier_delivery_line dl ON dl.delivery_id = d.id
                     WHERE d.supplier_id = s.id) AS total_cost,
                   (SELECT max(d.delivery_date) FROM supplier_delivery d WHERE d.supplier_id = s.id) AS last_delivery_date,
                   (SELECT count(*) FROM product p WHERE p.default_supplier_id = s.id) AS default_for_products
            FROM supplier s
            """;

    private final JdbcClient jdbc;

    SupplierQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<SupplierSummary> list() {
        return jdbc.sql(SUMMARY_SQL + " ORDER BY s.name").query((rs, n) -> summary(rs)).list();
    }

    public Optional<SupplierSummary> detail(long id) {
        return jdbc.sql(SUMMARY_SQL + " WHERE s.id = :id").param("id", id).query((rs, n) -> summary(rs)).optional();
    }

    public boolean exists(long id) {
        return jdbc.sql("SELECT count(*) FROM supplier WHERE id = :id").param("id", id).query(Long.class).single() > 0;
    }

    public List<SupplierDelivery> deliveries(long supplierId) {
        return jdbc.sql("""
                SELECT d.id, d.delivery_number, d.delivery_date, d.supplier_reference, d.received_by,
                       count(dl.id) AS line_count, coalesce(sum(dl.quantity), 0) AS units,
                       coalesce(sum(dl.quantity * dl.unit_cost), 0) AS total_cost
                FROM supplier_delivery d
                LEFT JOIN supplier_delivery_line dl ON dl.delivery_id = d.id
                WHERE d.supplier_id = :id
                GROUP BY d.id
                ORDER BY d.delivery_date DESC, d.id DESC
                """)
                .param("id", supplierId)
                .query((rs, n) -> new SupplierDelivery(
                        rs.getLong("id"),
                        rs.getString("delivery_number"),
                        rs.getObject("delivery_date", LocalDate.class),
                        rs.getString("supplier_reference"),
                        rs.getString("received_by"),
                        rs.getInt("line_count"),
                        rs.getInt("units"),
                        rs.getBigDecimal("total_cost")))
                .list();
    }

    public List<SupplierProduct> products(long supplierId) {
        return jdbc.sql("""
                SELECT p.id, p.sku, p.name, c.name AS category_name, p.stock_on_hand,
                       p.default_supplier_id = :id AS is_default,
                       sum(dl.quantity) AS units_delivered,
                       max(d.delivery_date) AS last_delivered,
                       (array_agg(dl.unit_cost ORDER BY d.delivery_date DESC, d.id DESC))[1] AS last_unit_cost
                FROM supplier_delivery d
                JOIN supplier_delivery_line dl ON dl.delivery_id = d.id
                JOIN product p ON p.id = dl.product_id
                JOIN category c ON c.id = p.category_id
                WHERE d.supplier_id = :id
                GROUP BY p.id, c.name
                ORDER BY c.name, p.name
                """)
                .param("id", supplierId)
                .query((rs, n) -> new SupplierProduct(
                        rs.getLong("id"),
                        rs.getString("sku"),
                        rs.getString("name"),
                        rs.getString("category_name"),
                        rs.getLong("units_delivered"),
                        rs.getBigDecimal("last_unit_cost"),
                        rs.getObject("last_delivered", LocalDate.class),
                        rs.getInt("stock_on_hand"),
                        rs.getBoolean("is_default")))
                .list();
    }

    private static SupplierSummary summary(ResultSet rs) throws SQLException {
        return new SupplierSummary(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("contact_name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("city"),
                rs.getString("country"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getLong("delivery_count"),
                rs.getBigDecimal("total_cost"),
                rs.getObject("last_delivery_date", LocalDate.class),
                rs.getLong("default_for_products"));
    }
}

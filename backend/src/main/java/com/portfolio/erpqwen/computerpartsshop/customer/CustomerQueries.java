package com.portfolio.erpqwen.computerpartsshop.customer;

import com.portfolio.erpqwen.computerpartsshop.customer.CustomerDtos.CustomerInvoice;
import com.portfolio.erpqwen.computerpartsshop.customer.CustomerDtos.CustomerProduct;
import com.portfolio.erpqwen.computerpartsshop.customer.CustomerDtos.CustomerSummary;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only SQL for the customer screens. */
@Repository
public class CustomerQueries {

    private static final String SUMMARY_SQL = """
            SELECT c.id, c.customer_number, c.customer_type, c.name, c.contact_name, c.email, c.phone,
                   c.city, c.country, c.vat_number, c.created_at,
                   count(i.id) AS invoice_count,
                   coalesce(sum(i.total_gross), 0) AS total_gross,
                   coalesce(sum(i.total_gross) FILTER (WHERE i.status = 'OPEN'), 0) AS open_gross,
                   max(i.invoice_date) AS last_invoice_date
            FROM customer c
            LEFT JOIN sales_invoice i ON i.customer_id = c.id
            """;

    private static final String SUMMARY_GROUP_BY = " GROUP BY c.id";

    private final JdbcClient jdbc;

    CustomerQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CustomerSummary> list() {
        return jdbc.sql(SUMMARY_SQL + SUMMARY_GROUP_BY + " ORDER BY c.name")
                .query((rs, n) -> summary(rs))
                .list();
    }

    public Optional<CustomerSummary> detail(long id) {
        return jdbc.sql(SUMMARY_SQL + " WHERE c.id = :id" + SUMMARY_GROUP_BY)
                .param("id", id)
                .query((rs, n) -> summary(rs))
                .optional();
    }

    public boolean exists(long id) {
        return jdbc.sql("SELECT count(*) FROM customer WHERE id = :id").param("id", id).query(Long.class).single() > 0;
    }

    public List<CustomerInvoice> invoices(long customerId) {
        return jdbc.sql("""
                SELECT i.id, i.invoice_number, i.invoice_date, i.status, i.payment_method, i.total_net, i.total_gross,
                       count(il.id) AS line_count, coalesce(sum(il.quantity), 0) AS units
                FROM sales_invoice i
                LEFT JOIN sales_invoice_line il ON il.invoice_id = i.id
                WHERE i.customer_id = :id
                GROUP BY i.id
                ORDER BY i.invoice_date DESC, i.id DESC
                """)
                .param("id", customerId)
                .query((rs, n) -> new CustomerInvoice(
                        rs.getLong("id"),
                        rs.getString("invoice_number"),
                        rs.getObject("invoice_date", LocalDate.class),
                        rs.getString("status"),
                        rs.getString("payment_method"),
                        rs.getInt("line_count"),
                        rs.getInt("units"),
                        rs.getBigDecimal("total_net"),
                        rs.getBigDecimal("total_gross")))
                .list();
    }

    public List<CustomerProduct> products(long customerId) {
        return jdbc.sql("""
                SELECT p.id, p.sku, p.name, cat.name AS category_name,
                       sum(il.quantity) AS quantity, sum(il.line_total) AS total_gross,
                       max(i.invoice_date) AS last_bought, count(DISTINCT i.id) AS invoice_count
                FROM sales_invoice i
                JOIN sales_invoice_line il ON il.invoice_id = i.id
                JOIN product p ON p.id = il.product_id
                JOIN category cat ON cat.id = p.category_id
                WHERE i.customer_id = :id
                GROUP BY p.id, p.sku, p.name, cat.name
                ORDER BY last_bought DESC, p.name
                """)
                .param("id", customerId)
                .query((rs, n) -> new CustomerProduct(
                        rs.getLong("id"),
                        rs.getString("sku"),
                        rs.getString("name"),
                        rs.getString("category_name"),
                        rs.getLong("quantity"),
                        rs.getBigDecimal("total_gross"),
                        rs.getObject("last_bought", LocalDate.class),
                        rs.getLong("invoice_count")))
                .list();
    }

    private static CustomerSummary summary(ResultSet rs) throws SQLException {
        return new CustomerSummary(
                rs.getLong("id"),
                rs.getString("customer_number"),
                rs.getString("customer_type"),
                rs.getString("name"),
                rs.getString("contact_name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("city"),
                rs.getString("country"),
                rs.getString("vat_number"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getLong("invoice_count"),
                rs.getBigDecimal("total_gross"),
                rs.getBigDecimal("open_gross"),
                rs.getObject("last_invoice_date", LocalDate.class));
    }
}

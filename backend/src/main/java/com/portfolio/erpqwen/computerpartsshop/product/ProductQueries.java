package com.portfolio.erpqwen.computerpartsshop.product;

import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.BomLink;
import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.CategoryItem;
import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.ProductDelivery;
import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.ProductDetail;
import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.ProductListItem;
import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.ProductSale;
import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.SupplierRef;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Read-only SQL for the product screens. Reads go straight to SQL and return records,
 * so every screen gets exactly the joins and columns it shows.
 */
@Repository
public class ProductQueries {

    private static final TypeReference<LinkedHashMap<String, Object>> ATTRIBUTES_TYPE = new TypeReference<>() {
    };

    private final JdbcClient jdbc;
    private final JsonMapper json;

    ProductQueries(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public List<CategoryItem> categories() {
        return jdbc.sql("""
                SELECT c.id, c.code, c.name, count(p.id) AS product_count
                FROM category c LEFT JOIN product p ON p.category_id = c.id
                GROUP BY c.id, c.code, c.name
                ORDER BY c.name
                """)
                .query((rs, n) -> new CategoryItem(rs.getLong("id"), rs.getString("code"), rs.getString("name"),
                        rs.getLong("product_count")))
                .list();
    }

    public List<ProductListItem> list(ProductFilter filter) {
        StringBuilder sql = new StringBuilder("""
                SELECT p.id, p.sku, p.name, p.brand, c.code AS category_code, c.name AS category_name,
                       p.price, p.stock_on_hand, p.reorder_level, p.is_prebuilt, p.active, p.attributes::text AS attributes
                FROM product p JOIN category c ON c.id = p.category_id
                WHERE 1 = 1
                """);
        Map<String, Object> params = new LinkedHashMap<>();
        if (filter.category() != null) {
            sql.append(" AND c.code = :category");
            params.put("category", filter.category());
        }
        if (filter.search() != null) {
            sql.append(" AND (p.name ILIKE :search OR p.sku ILIKE :search OR p.brand ILIKE :search)");
            params.put("search", "%" + filter.search() + "%");
        }
        if (filter.lowStock()) {
            sql.append(" AND p.stock_on_hand <= p.reorder_level");
        }
        if (filter.prebuilt() != null) {
            sql.append(" AND p.is_prebuilt = :prebuilt");
            params.put("prebuilt", filter.prebuilt());
        }
        sql.append(" ORDER BY c.name, p.name");

        return jdbc.sql(sql.toString())
                .params(params)
                .query((rs, n) -> new ProductListItem(
                        rs.getLong("id"),
                        rs.getString("sku"),
                        rs.getString("name"),
                        rs.getString("brand"),
                        rs.getString("category_code"),
                        rs.getString("category_name"),
                        rs.getBigDecimal("price"),
                        rs.getInt("stock_on_hand"),
                        rs.getInt("reorder_level"),
                        rs.getInt("stock_on_hand") <= rs.getInt("reorder_level"),
                        rs.getBoolean("is_prebuilt"),
                        rs.getBoolean("active"),
                        attributes(rs)))
                .list();
    }

    public Optional<ProductDetail> detail(long id) {
        return jdbc.sql("""
                SELECT p.id, p.sku, p.name, p.brand, c.code AS category_code, c.name AS category_name,
                       p.description, p.price, p.stock_on_hand, p.reorder_level, p.is_prebuilt, p.active,
                       p.attributes::text AS attributes, p.created_at,
                       s.id AS supplier_id, s.name AS supplier_name,
                       (SELECT dl.unit_cost FROM supplier_delivery_line dl
                          JOIN supplier_delivery d ON d.id = dl.delivery_id
                         WHERE dl.product_id = p.id
                         ORDER BY d.delivery_date DESC, d.id DESC LIMIT 1) AS last_unit_cost,
                       (SELECT max(d.delivery_date) FROM supplier_delivery_line dl
                          JOIN supplier_delivery d ON d.id = dl.delivery_id
                         WHERE dl.product_id = p.id) AS last_delivery_date,
                       (SELECT max(i.invoice_date) FROM sales_invoice_line il
                          JOIN sales_invoice i ON i.id = il.invoice_id
                         WHERE il.product_id = p.id) AS last_sale_date,
                       (SELECT coalesce(sum(il.quantity), 0) FROM sales_invoice_line il
                          JOIN sales_invoice i ON i.id = il.invoice_id
                         WHERE il.product_id = p.id AND i.invoice_date > current_date - INTERVAL '12 months') AS units_sold
                FROM product p
                JOIN category c ON c.id = p.category_id
                LEFT JOIN supplier s ON s.id = p.default_supplier_id
                WHERE p.id = :id
                """)
                .param("id", id)
                .query((rs, n) -> new ProductDetail(
                        rs.getLong("id"),
                        rs.getString("sku"),
                        rs.getString("name"),
                        rs.getString("brand"),
                        rs.getString("category_code"),
                        rs.getString("category_name"),
                        rs.getString("description"),
                        rs.getBigDecimal("price"),
                        rs.getInt("stock_on_hand"),
                        rs.getInt("reorder_level"),
                        rs.getInt("stock_on_hand") <= rs.getInt("reorder_level"),
                        rs.getBoolean("is_prebuilt"),
                        rs.getBoolean("active"),
                        attributes(rs),
                        rs.getObject("supplier_id") == null ? null
                                : new SupplierRef(rs.getLong("supplier_id"), rs.getString("supplier_name")),
                        rs.getBigDecimal("last_unit_cost"),
                        localDate(rs, "last_delivery_date"),
                        localDate(rs, "last_sale_date"),
                        rs.getLong("units_sold"),
                        rs.getTimestamp("created_at").toInstant()))
                .optional();
    }

    public boolean exists(long id) {
        return jdbc.sql("SELECT count(*) FROM product WHERE id = :id").param("id", id).query(Long.class).single() > 0;
    }

    public List<ProductDelivery> deliveries(long productId) {
        return jdbc.sql("""
                SELECT d.id, d.delivery_number, d.delivery_date, s.id AS supplier_id, s.name AS supplier_name,
                       d.supplier_reference, dl.quantity, dl.unit_cost
                FROM supplier_delivery_line dl
                JOIN supplier_delivery d ON d.id = dl.delivery_id
                JOIN supplier s ON s.id = d.supplier_id
                WHERE dl.product_id = :id
                ORDER BY d.delivery_date DESC, d.id DESC, dl.line_no
                """)
                .param("id", productId)
                .query((rs, n) -> new ProductDelivery(
                        rs.getLong("id"),
                        rs.getString("delivery_number"),
                        localDate(rs, "delivery_date"),
                        rs.getLong("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getString("supplier_reference"),
                        rs.getInt("quantity"),
                        rs.getBigDecimal("unit_cost")))
                .list();
    }

    public List<ProductSale> sales(long productId) {
        return jdbc.sql("""
                SELECT i.id, i.invoice_number, i.invoice_date, cu.id AS customer_id, cu.name AS customer_name,
                       il.quantity, il.unit_price, il.discount_pct, il.line_total
                FROM sales_invoice_line il
                JOIN sales_invoice i ON i.id = il.invoice_id
                JOIN customer cu ON cu.id = i.customer_id
                WHERE il.product_id = :id
                ORDER BY i.invoice_date DESC, i.id DESC, il.line_no
                """)
                .param("id", productId)
                .query((rs, n) -> new ProductSale(
                        rs.getLong("id"),
                        rs.getString("invoice_number"),
                        localDate(rs, "invoice_date"),
                        rs.getLong("customer_id"),
                        rs.getString("customer_name"),
                        rs.getInt("quantity"),
                        rs.getBigDecimal("unit_price"),
                        rs.getBigDecimal("discount_pct"),
                        rs.getBigDecimal("line_total")))
                .list();
    }

    /** The components of a pre-built PC. */
    public List<BomLink> parts(long prebuiltId) {
        return bomLinks("b.component_product_id", "b.prebuilt_product_id", prebuiltId);
    }

    /** The pre-built PCs that use a component. */
    public List<BomLink> usedIn(long componentId) {
        return bomLinks("b.prebuilt_product_id", "b.component_product_id", componentId);
    }

    private List<BomLink> bomLinks(String linkedColumn, String filterColumn, long id) {
        // Both column names are constants from this class, never user input.
        return jdbc.sql("""
                SELECT p.id, p.sku, p.name, c.code AS category_code, c.name AS category_name,
                       b.quantity, p.price, p.stock_on_hand
                FROM bom_item b
                JOIN product p ON p.id = %s
                JOIN category c ON c.id = p.category_id
                WHERE %s = :id
                ORDER BY c.name, p.name
                """.formatted(linkedColumn, filterColumn))
                .param("id", id)
                .query((rs, n) -> new BomLink(
                        rs.getLong("id"),
                        rs.getString("sku"),
                        rs.getString("name"),
                        rs.getString("category_code"),
                        rs.getString("category_name"),
                        rs.getInt("quantity"),
                        rs.getBigDecimal("price"),
                        rs.getInt("stock_on_hand")))
                .list();
    }

    private Map<String, Object> attributes(ResultSet rs) throws SQLException {
        String text = rs.getString("attributes");
        return text == null ? Map.of() : json.readValue(text, ATTRIBUTES_TYPE);
    }

    private static LocalDate localDate(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, LocalDate.class);
    }

    /** Optional server-side filters; the grid also filters in the browser. */
    public record ProductFilter(String category, String search, boolean lowStock, Boolean prebuilt) {

        public ProductFilter {
            category = blankToNull(category);
            search = blankToNull(search);
        }

        private static String blankToNull(String value) {
            return value == null || value.isBlank() ? null : value.trim();
        }
    }
}

package com.portfolio.erpqwen.computerpartsshop.assistant;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The fixed, parameterised SQL behind the assistant's tools. The model only fills in
 * values; it never writes this SQL, so these queries run on the normal app login.
 */
@Repository
class AssistantQueries {

    /** Text that a product's words are matched against: name, brand, SKU, category and specs. */
    private static final String PRODUCT_TEXT =
            "(p.name || ' ' || p.brand || ' ' || p.sku || ' ' || c.code || ' ' || c.name || ' ' || p.attributes::text)";

    /** Words that say nothing about which product is meant. */
    private static final Set<String> STOP_WORDS = Set.of("a", "an", "the", "of", "our", "us", "we", "for", "with",
            "and", "or", "from", "in", "computer", "item", "items", "product", "products", "unit", "units", "one");

    private static final Pattern ATTRIBUTE_KEY = Pattern.compile("[a-z0-9_]{1,40}");

    /** Keys whose value is a number with the unit in the key, e.g. size_mm, voltage_v. */
    private static final Pattern UNIT_KEY = Pattern.compile(".*_(mm|m|v|w|gb|tb|hz|mhz|ghz|inch|g|mts|mbps|rpm|dpi)");

    private final JdbcClient jdbc;

    AssistantQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    record ProductCriteria(String text, String category, String color, Map<String, String> attributes,
            BigDecimal maxPrice, boolean inStockOnly) {
    }

    record ProductRow(long id, String name, String category, BigDecimal price, int stock, String specs) {
    }

    record SaleCriteria(String product, String category, String color, String customer, Integer quantity,
            LocalDate from, LocalDate to) {
    }

    record SaleRow(long invoiceId, String invoiceNumber, LocalDate date, long customerId, String customer,
            long productId, String product, int quantity, BigDecimal lineTotal) {
    }

    record UsageRow(long id, String name, String category, String via) {
    }

    /** Products matching every given criterion, plus how many matched in total. */
    Page<ProductRow> findProducts(ProductCriteria criteria, int limit) {
        Where where = new Where();
        where.words(PRODUCT_TEXT, criteria.text());
        where.category(criteria.category());
        where.color(criteria.color());
        where.attributes(criteria.attributes());
        if (criteria.maxPrice() != null) {
            where.add("p.price <= " + where.param(criteria.maxPrice()));
        }
        if (criteria.inStockOnly()) {
            where.add("p.stock_on_hand > 0");
        }
        String from = " FROM product p JOIN category c ON c.id = p.category_id" + where.sql();
        long total = jdbc.sql("SELECT count(*)" + from).params(where.params).query(Long.class).single();
        List<ProductRow> rows = jdbc.sql("""
                SELECT p.id, p.name, c.code AS category, p.price, p.stock_on_hand, p.attributes::text AS specs
                """ + from + " ORDER BY p.is_prebuilt, c.code, p.name LIMIT " + limit)
                .params(where.params)
                .query((rs, n) -> new ProductRow(rs.getLong("id"), rs.getString("name"), rs.getString("category"),
                        rs.getBigDecimal("price"), rs.getInt("stock_on_hand"), rs.getString("specs")))
                .list();
        return new Page<>(rows, total);
    }

    /** Invoice lines matching every given criterion, newest first. */
    Page<SaleRow> findSales(SaleCriteria criteria, int limit) {
        Where where = new Where();
        where.words(PRODUCT_TEXT, criteria.product());
        where.category(criteria.category());
        where.color(criteria.color());
        if (criteria.customer() != null) {
            String like = where.param("%" + criteria.customer() + "%");
            where.add("(cu.name ILIKE " + like + " OR cu.contact_name ILIKE " + like + " OR cu.customer_number ILIKE "
                    + like + ")");
        }
        if (criteria.quantity() != null) {
            where.add("il.quantity = " + where.param(criteria.quantity()));
        }
        if (criteria.from() != null) {
            where.add("i.invoice_date >= " + where.param(criteria.from()));
        }
        if (criteria.to() != null) {
            where.add("i.invoice_date <= " + where.param(criteria.to()));
        }
        String from = """
                 FROM sales_invoice_line il
                 JOIN sales_invoice i ON i.id = il.invoice_id
                 JOIN customer cu ON cu.id = i.customer_id
                 JOIN product p ON p.id = il.product_id
                 JOIN category c ON c.id = p.category_id
                """ + where.sql();
        long total = jdbc.sql("SELECT count(*)" + from).params(where.params).query(Long.class).single();
        List<SaleRow> rows = jdbc.sql("""
                SELECT i.id AS invoice_id, i.invoice_number, i.invoice_date, cu.id AS customer_id, cu.name AS customer,
                       p.id AS product_id, p.name AS product, il.quantity, il.line_total
                """ + from + " ORDER BY i.invoice_date DESC, i.id DESC, il.line_no LIMIT " + limit)
                .params(where.params)
                .query((rs, n) -> new SaleRow(rs.getLong("invoice_id"), rs.getString("invoice_number"),
                        rs.getObject("invoice_date", LocalDate.class), rs.getLong("customer_id"),
                        rs.getString("customer"), rs.getLong("product_id"), rs.getString("product"),
                        rs.getInt("quantity"), rs.getBigDecimal("line_total")))
                .list();
        return new Page<>(rows, total);
    }

    /** Ids and names of the products that could be the component the user describes. */
    Map<Long, String> findComponents(String text, String category, Map<String, String> attributes) {
        Where where = new Where();
        where.words(PRODUCT_TEXT, text);
        where.category(category);
        where.attributes(attributes);
        Map<Long, String> components = new LinkedHashMap<>();
        jdbc.sql("SELECT p.id, p.name FROM product p JOIN category c ON c.id = p.category_id" + where.sql()
                + " ORDER BY p.name LIMIT 200")
                .params(where.params)
                .query(rs -> {
                    components.put(rs.getLong("id"), rs.getString("name"));
                });
        return components;
    }

    /** Products whose own specs say they come with fans of this size (cases, CPU coolers). */
    List<UsageRow> productsWithIncludedFans(Integer sizeMm, Integer thicknessMm, Integer voltageV) {
        Where where = new Where();
        where.add("p.attributes->>'fan_size_mm' IS NOT NULL");
        Map<String, String> fan = new LinkedHashMap<>();
        putIfSet(fan, "fan_size_mm", sizeMm);
        putIfSet(fan, "fan_thickness_mm", thicknessMm);
        putIfSet(fan, "fan_voltage_v", voltageV);
        where.attributes(fan);
        return jdbc.sql("""
                SELECT p.id, p.name, c.code AS category,
                       'comes with ' || coalesce(p.attributes->>'fan_count', '?') || ' x '
                         || (p.attributes->>'fan_size_mm') || ' mm fan(s)'
                         || coalesce(', ' || (p.attributes->>'fan_thickness_mm') || ' mm thick', '')
                         || coalesce(', ' || (p.attributes->>'fan_voltage_v') || ' V', '') AS via
                FROM product p JOIN category c ON c.id = p.category_id
                """ + where.sql() + " ORDER BY c.code, p.name")
                .params(where.params)
                .query((rs, n) -> new UsageRow(rs.getLong("id"), rs.getString("name"), rs.getString("category"),
                        rs.getString("via")))
                .list();
    }

    /** The pre-built PCs whose bill of materials contains any of these products. */
    List<UsageRow> prebuiltsContaining(Collection<Long> componentIds) {
        if (componentIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("""
                SELECT pb.id, pb.name, c.code AS category,
                       'contains ' || b.quantity || ' x ' || comp.name AS via
                FROM bom_item b
                JOIN product pb ON pb.id = b.prebuilt_product_id
                JOIN category c ON c.id = pb.category_id
                JOIN product comp ON comp.id = b.component_product_id
                WHERE b.component_product_id IN (:ids)
                ORDER BY pb.name, comp.name
                """)
                .param("ids", componentIds)
                .query((rs, n) -> new UsageRow(rs.getLong("id"), rs.getString("name"), rs.getString("category"),
                        rs.getString("via")))
                .list();
    }

    record Page<T>(List<T> rows, long total) {
    }

    /** A category's code and name, or a supplier's id (as text) and name. */
    record Named(String key, String name) {
    }

    /** Categories by code ("GPU", "gpus") or, if no code matches, by part of the name ("graphics"). */
    List<Named> findCategories(String text) {
        String code = text.trim().toUpperCase(Locale.ROOT);
        String singular = code.endsWith("S") ? code.substring(0, code.length() - 1) : code;
        return jdbc.sql("""
                SELECT code, name FROM category
                WHERE upper(code) IN (:code, :singular)
                   OR (NOT EXISTS (SELECT 1 FROM category WHERE upper(code) IN (:code, :singular))
                       AND name ILIKE :like)
                ORDER BY code
                """)
                .param("code", code)
                .param("singular", singular)
                .param("like", "%" + text.trim() + "%")
                .query((rs, n) -> new Named(rs.getString("code"), rs.getString("name")))
                .list();
    }

    /** Suppliers whose name contains all the given words. */
    List<Named> findSuppliers(String text) {
        Where where = new Where();
        where.words("s.name", text);
        return jdbc.sql("SELECT s.id, s.name FROM supplier s" + where.sql() + " ORDER BY s.name LIMIT 5")
                .params(where.params)
                .query((rs, n) -> new Named(Long.toString(rs.getLong("id")), rs.getString("name")))
                .list();
    }

    private static void putIfSet(Map<String, String> map, String key, Integer value) {
        if (value != null) {
            map.put(key, value.toString());
        }
    }

    /** Splits free text into search words: drops filler words and a plural "s". */
    static List<String> searchWords(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<String> words = new ArrayList<>();
        for (String raw : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}.+-]+")) {
            String word = raw.replaceAll("^[.+-]+|[.+-]+$", "");
            if (word.isEmpty() || STOP_WORDS.contains(word)) {
                continue;
            }
            if (word.length() > 3 && word.endsWith("s") && !word.endsWith("ss")) {
                word = word.substring(0, word.length() - 1);
            }
            words.add(word);
        }
        return words;
    }

    /** Builds an AND-ed WHERE clause with named parameters. */
    private static final class Where {

        private final List<String> conditions = new ArrayList<>();
        private final Map<String, Object> params = new LinkedHashMap<>();

        String param(Object value) {
            String name = "p" + params.size();
            params.put(name, value);
            return ":" + name;
        }

        void add(String condition) {
            conditions.add(condition);
        }

        void words(String column, String text) {
            for (String word : searchWords(text)) {
                add(column + " ILIKE " + param("%" + word + "%"));
            }
        }

        /** Matches a category code (CASE) or a word of its name ("graphics card"). */
        void category(String category) {
            if (category == null || category.isBlank()) {
                return;
            }
            String text = category.trim();
            String singular = text.length() > 3 && text.toLowerCase(Locale.ROOT).endsWith("s")
                    ? text.substring(0, text.length() - 1)
                    : text;
            String codes = "(" + param(singular.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "")) + ", "
                    + param(text.toUpperCase(Locale.ROOT)) + ")";
            // An exact code wins: "case" means CASE, not also FAN ("Case fans").
            add("(c.code IN " + codes + " OR (NOT EXISTS (SELECT 1 FROM category x WHERE x.code IN " + codes
                    + ") AND c.name ILIKE " + param("%" + singular + "%") + "))");
        }

        void color(String color) {
            if (color == null || color.isBlank()) {
                return;
            }
            add("(p.attributes->>'color' ILIKE " + param(color.trim()) + " OR p.attributes->>'color_name' ILIKE "
                    + param("%" + color.trim() + "%") + ")");
        }

        /** key=value spec filters; keys are checked, values are bound, numbers compare as numbers. */
        void attributes(Map<String, String> attributes) {
            if (attributes == null) {
                return;
            }
            attributes.forEach((key, value) -> {
                if (!ATTRIBUTE_KEY.matcher(key).matches() || value == null || value.isBlank()) {
                    return;
                }
                String clean = value.trim();
                if (UNIT_KEY.matcher(key).matches()) {
                    clean = clean.replaceAll("^(\\d+(?:\\.\\d+)?)\\s*[a-zA-Z]+$", "$1"); // "120mm" -> "120"
                }
                add("p.attributes->>" + param(key) + " ILIKE " + param(clean));
            });
        }

        String sql() {
            return conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
        }
    }

    /** Parses "size_mm=120, voltage_v=12" into a map; anything that is not key=value is skipped. */
    static Map<String, String> parseAttributes(String text) {
        Map<String, String> result = new LinkedHashMap<>();
        if (text == null || text.isBlank()) {
            return result;
        }
        Arrays.stream(text.split("[,;]"))
                .map(String::trim)
                .filter(part -> part.contains("=") || part.contains(":"))
                .forEach(part -> {
                    String[] kv = part.split("[=:]", 2);
                    result.put(kv[0].trim().toLowerCase(Locale.ROOT).replace(' ', '_'),
                            kv[1].trim().replaceAll("^\"|\"$", ""));
                });
        return result;
    }
}

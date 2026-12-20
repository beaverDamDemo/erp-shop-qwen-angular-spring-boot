package com.portfolio.erpqwen.computerpartsshop.seed;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Fills the business tables with a year of generated, backdated shop history.
 *
 * erp.seed.mode:
 *   if-empty (default) - seed only when there are no products yet
 *   reset              - wipe all business data and seed again, ending today
 *   off                - do nothing
 *
 * Reseed before a recording:  java -jar backend.jar --erp.seed.mode=reset
 */
@Component
@Order(10)
class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final String mode;

    DemoDataSeeder(JdbcTemplate jdbc, TransactionTemplate tx, @Value("${erp.seed.mode:if-empty}") String mode) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.mode = mode;
    }

    @Override
    public void run(ApplicationArguments args) {
        switch (mode) {
            case "off" -> {
            }
            case "reset" -> seed(true);
            case "if-empty" -> {
                Integer count = jdbc.queryForObject("SELECT count(*) FROM product", Integer.class);
                if (count == null || count == 0) seed(false);
            }
            default -> throw new IllegalArgumentException("erp.seed.mode must be if-empty, reset or off, not: " + mode);
        }
    }

    void seed(boolean wipe) {
        long start = System.currentTimeMillis();
        DemoDataGenerator g = new DemoDataGenerator(ZonedDateTime.now()).generate();
        tx.executeWithoutResult(status -> {
            if (wipe) {
                jdbc.execute("TRUNCATE stock_movement, supplier_delivery_line, supplier_delivery, sales_invoice_line, "
                        + "sales_invoice, bom_item, product, customer, supplier, category");
            }
            write(g);
            resyncIdSequences();
        });
        log.info("Seeded demo data in {} ms: {} products ({} pre-built), {} customers, {} invoices / {} lines, "
                        + "{} deliveries / {} lines, {} stock movements",
                System.currentTimeMillis() - start, g.products.size(),
                g.products.stream().filter(p -> p.prebuilt).count(), g.customers.size(), g.invoices.size(),
                g.invoiceLines.size(), g.deliveries.size(), g.deliveryLines.size(), g.movements.size());
    }

    /** The seed writes explicit IDs; move the app's ID sequences past them (see V3__id_sequences.sql). */
    private void resyncIdSequences() {
        for (String table : List.of("product", "supplier_delivery", "supplier_delivery_line", "stock_movement")) {
            jdbc.queryForObject("SELECT setval('" + table + "_id_seq', (SELECT coalesce(max(id), 0) + 1 FROM "
                    + table + "), false)", Long.class);
        }
    }

    private void write(DemoDataGenerator g) {
        batch("INSERT INTO category (id, code, name) VALUES (?, ?, ?)",
                g.categories, c -> new Object[]{c.id(), c.code(), c.name()});
        batch("INSERT INTO supplier (id, name, contact_name, email, phone, city, country, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                g.suppliers, s -> new Object[]{s.id(), s.name(), s.contact(), s.email(), s.phone(), s.city(), s.country(), s.createdAt()});
        batch("INSERT INTO customer (id, customer_number, customer_type, name, contact_name, email, phone, city, country, vat_number, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                g.customers, c -> new Object[]{c.id(), c.number(), c.type(), c.name(), c.contact(), c.email(), c.phone(),
                        c.city(), c.country(), c.vatNumber(), c.createdAt()});
        batch("INSERT INTO product (id, sku, name, brand, category_id, default_supplier_id, description, price, stock_on_hand, "
                        + "reorder_level, is_prebuilt, active, attributes, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, true, ?::jsonb, ?)",
                g.products, p -> new Object[]{p.id, p.sku, p.name, p.brand, p.categoryId, p.supplierId, p.description, p.price,
                        p.stock, p.reorderLevel, p.prebuilt, toJson(p.attrs), p.createdAt});
        batch("INSERT INTO bom_item (prebuilt_product_id, component_product_id, quantity) VALUES (?, ?, ?)",
                g.bom, b -> new Object[]{b.prebuiltId(), b.componentId(), b.quantity()});
        batch("INSERT INTO supplier_delivery (id, delivery_number, supplier_id, delivery_date, supplier_reference, received_by, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                g.deliveries, d -> new Object[]{d.id(), d.number(), d.supplierId(), d.date(), d.supplierRef(), d.receivedBy(), d.createdAt()});
        batch("INSERT INTO supplier_delivery_line (id, delivery_id, line_no, product_id, quantity, unit_cost) VALUES (?, ?, ?, ?, ?, ?)",
                g.deliveryLines, l -> new Object[]{l.id(), l.deliveryId(), l.lineNo(), l.productId(), l.quantity(), l.unitCost()});
        batch("INSERT INTO sales_invoice (id, invoice_number, customer_id, invoice_date, status, payment_method, total_net, total_vat, "
                        + "total_gross, created_by, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                g.invoices, i -> new Object[]{i.id(), i.number(), i.customerId(), i.date(), i.status(), i.payment(), i.net(), i.vat(),
                        i.gross(), i.createdBy(), i.createdAt()});
        batch("INSERT INTO sales_invoice_line (id, invoice_id, line_no, product_id, quantity, unit_price, discount_pct, line_total) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                g.invoiceLines, l -> new Object[]{l.id(), l.invoiceId(), l.lineNo(), l.productId(), l.quantity(), l.unitPrice(),
                        l.discountPct(), l.lineTotal()});
        batch("INSERT INTO stock_movement (id, product_id, movement_type, quantity, stock_after, reference_type, reference_id, note, moved_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                g.movements, m -> new Object[]{m.id(), m.productId(), m.type(), m.quantity(), m.stockAfter(), m.refType(), m.refId(),
                        m.note(), m.movedAt()});
    }

    private <T> void batch(String sql, List<T> rows, Function<T, Object[]> mapper) {
        jdbc.batchUpdate(sql, rows.stream().map(mapper).toList());
    }

    /** Minimal JSON writer for the flat attribute maps (strings, numbers, booleans, lists of strings). */
    static String toJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (!first) sb.append(',');
            first = false;
            sb.append(quote(e.getKey())).append(':').append(value(e.getValue()));
        }
        return sb.append('}').toString();
    }

    private static String value(Object v) {
        if (v == null) return "null";
        if (v instanceof Number || v instanceof Boolean) return v.toString();
        if (v instanceof List<?> list) {
            return "[" + String.join(",", list.stream().map(DemoDataSeeder::value).toList()) + "]";
        }
        return quote(v.toString());
    }

    private static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append('"').toString();
    }
}

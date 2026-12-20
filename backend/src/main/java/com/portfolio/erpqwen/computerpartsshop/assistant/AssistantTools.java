package com.portfolio.erpqwen.computerpartsshop.assistant;

import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.EntityRef;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.ResultItem;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantQueries.Page;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantQueries.ProductCriteria;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantQueries.ProductRow;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantQueries.SaleCriteria;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantQueries.SaleRow;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantQueries.UsageRow;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/**
 * The functions the model may call. A new instance is made for every question, holding that
 * question's trace and "today". Every tool only reads data. Errors go back to the model as
 * text (so it can try again or explain), never as exceptions.
 */
final class AssistantTools {

    private static final Logger log = LoggerFactory.getLogger(AssistantTools.class);

    static final String SQL_SCHEMA = """
            category(id, code, name)
            product(id, sku, name, brand, category_id, default_supplier_id, price, stock_on_hand, reorder_level, \
            is_prebuilt, active, attributes jsonb, created_at)
            bom_item(prebuilt_product_id, component_product_id, quantity) -- parts of our pre-built PCs
            customer(id, customer_number, customer_type BUSINESS|INDIVIDUAL, name, contact_name, email, phone, city, \
            country, vat_number, created_at)
            supplier(id, name, contact_name, email, phone, city, country, created_at)
            sales_invoice(id, invoice_number, customer_id, invoice_date, status OPEN|PAID, payment_method \
            CARD|CASH|BANK_TRANSFER, total_net, total_vat, total_gross, created_by, created_at)
            sales_invoice_line(id, invoice_id, line_no, product_id, quantity, unit_price, discount_pct, line_total)
            supplier_delivery(id, delivery_number, supplier_id, delivery_date, supplier_reference, received_by, created_at)
            supplier_delivery_line(id, delivery_id, line_no, product_id, quantity, unit_cost)
            stock_movement(id, product_id, movement_type DELIVERY|SALE|ASSEMBLY_IN|ASSEMBLY_OUT, quantity, stock_after, \
            moved_at)""";

    /** Dates on cards, as on the rest of the UI: "16 Dec 2026". */
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private static final int PRODUCT_LIMIT = 15;
    private static final int SALE_LIMIT = 15;
    private static final int USAGE_LIMIT = 40;

    private final AssistantQueries queries;
    private final ReadOnlySql readOnlySql;
    private final AssistantTrace trace;
    private final LocalDate today;
    private final PageLinks pageLinks;
    private final NumberFormat eur = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IE"));

    AssistantTools(AssistantQueries queries, ReadOnlySql readOnlySql, AssistantTrace trace, LocalDate today) {
        this.queries = queries;
        this.readOnlySql = readOnlySql;
        this.trace = trace;
        this.today = today;
        this.pageLinks = new PageLinks(queries::findCategories, queries::findSuppliers);
    }

    @Tool(name = "findProducts", description = """
            Search the product catalog by name words, category, colour and specs. Use for questions about products, \
            their specs, prices or stock. Returns up to 15 products and the total number of matches.""")
    public Object findProducts(
            @ToolParam(required = false, description = "Words from the product name, brand or model, e.g. 'Noctua "
                    + "NF-A12x25' or 'RTX 4070'. Leave out words like 'computer' or 'item'.") String text,
            @ToolParam(required = false, description = CATEGORY_HELP) String category,
            @ToolParam(required = false, description = "Colour, e.g. white, black, grey") String color,
            @ToolParam(required = false, description = ATTRIBUTES_HELP) String attributes,
            @ToolParam(required = false, description = "Highest price in EUR") Double maxPrice,
            @ToolParam(required = false, description = "true = only products that are in stock") Boolean inStockOnly) {
        Map<String, Object> args = args("text", text, "category", category, "color", color, "attributes", attributes,
                "maxPrice", maxPrice, "inStockOnly", inStockOnly);
        return run("findProducts", args, () -> {
            ProductCriteria criteria = new ProductCriteria(text, category, color,
                    AssistantQueries.parseAttributes(attributes),
                    maxPrice == null ? null : BigDecimal.valueOf(maxPrice), Boolean.TRUE.equals(inStockOnly));
            Page<ProductRow> page = queries.findProducts(criteria, PRODUCT_LIMIT);
            List<ResultItem> items = page.rows().stream()
                    .map(p -> new ResultItem("product", p.id(), p.name(),
                            p.category() + " · " + eur.format(p.price()) + " · " + p.stock() + " in stock", List.of()))
                    .toList();
            trace.record("findProducts", args, null, items, page.rows().size());
            return Map.of(
                    "totalMatches", page.total(),
                    "products", page.rows().stream().map(p -> ordered(
                            "id", p.id(), "name", p.name(), "category", p.category(), "priceEur", p.price(),
                            "inStock", p.stock(), "specs", p.specs())).toList());
        });
    }

    @Tool(name = "findSales", description = """
            Search sales (invoice lines): who bought which product, how many and when. Use for questions like \
            'who bought ...', 'what did customer X buy', 'was a ... sold last week'. All filters are optional and \
            combined. Returns up to 15 sales, newest first, and the total number of matches.""")
    public Object findSales(
            @ToolParam(required = false, description = "Words from the product name, brand or model") String product,
            @ToolParam(required = false, description = CATEGORY_HELP) String category,
            @ToolParam(required = false, description = "Colour of the product, e.g. white") String color,
            @ToolParam(required = false, description = "Part of the customer's name or customer number") String customer,
            @ToolParam(required = false, description = "Exact number of units on the invoice line") Integer quantity,
            @ToolParam(required = false, description = "For a vague time like 'about a month ago' (= 30) or 'two "
                    + "weeks ago' (= 14): the number of days ago. A margin of about a quarter is added both ways.")
            Integer aroundDaysAgo,
            @ToolParam(required = false, description = "For 'in the past week' (= 7), 'last month' (= 30), 'today' "
                    + "(= 0): only sales from the last N days.") Integer withinLastDays,
            @ToolParam(required = false, description = "Earliest date, yyyy-mm-dd, if an exact date is given")
            String dateFrom,
            @ToolParam(required = false, description = "Latest date, yyyy-mm-dd, if an exact date is given")
            String dateTo) {
        Map<String, Object> args = args("product", product, "category", category, "color", color, "customer",
                customer, "quantity", quantity, "aroundDaysAgo", aroundDaysAgo, "withinLastDays", withinLastDays,
                "dateFrom", dateFrom, "dateTo", dateTo);
        return run("findSales", args, () -> {
            LocalDate[] range = dateRange(aroundDaysAgo, withinLastDays, dateFrom, dateTo);
            if (range[0] != null || range[1] != null) {
                args.put("searchedDates", (range[0] == null ? "…" : range[0]) + " to "
                        + (range[1] == null ? "…" : range[1]));
            }
            SaleCriteria criteria = new SaleCriteria(product, category, color, blankToNull(customer), quantity,
                    range[0], range[1]);
            Page<SaleRow> page = queries.findSales(criteria, SALE_LIMIT);
            List<ResultItem> items = page.rows().stream()
                    .map(s -> new ResultItem("invoice", s.invoiceId(), s.invoiceNumber() + " · " + s.customer(),
                            s.quantity() + " × " + s.product() + " · " + DAY.format(s.date()) + " · "
                                    + eur.format(s.lineTotal()),
                            List.of(new EntityRef("customer", s.customerId(), s.customer()),
                                    new EntityRef("product", s.productId(), s.product()))))
                    .toList();
            trace.record("findSales", args, null, items, page.rows().size());
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("totalMatches", page.total());
            result.put("searchedDates", args.get("searchedDates"));
            result.put("sales", page.rows().stream().map(s -> ordered(
                    "invoice", s.invoiceNumber(), "date", s.date().toString(), "customer", s.customer(),
                    "product", s.product(), "quantity", s.quantity(), "lineTotalEur", s.lineTotal())).toList());
            return result;
        });
    }

    @Tool(name = "findProductsUsingComponent", description = """
            Find which of our products use, contain or include a part: pre-built PCs whose parts list contains it, \
            and cases or CPU coolers that come with fans of a given size. Use for questions like 'which items use \
            a 120 mm fan' or 'which PCs contain the Ryzen 5 5600'. Describe the part by words and/or fan size.""")
    public Object findProductsUsingComponent(
            @ToolParam(required = false, description = "Words from the part's name or type, e.g. 'fan', 'Ryzen 5 "
                    + "5600', 'NZXT H6'") String component,
            @ToolParam(required = false, description = "Category of the part itself: " + CATEGORY_CODES)
            String category,
            @ToolParam(required = false, description = "Fan size in mm, e.g. 120 or 140") Integer sizeMm,
            @ToolParam(required = false, description = "Fan thickness in mm, e.g. 25") Integer thicknessMm,
            @ToolParam(required = false, description = "Voltage in V, e.g. 12") Integer voltageV) {
        Map<String, Object> args = args("component", component, "category", category, "sizeMm", sizeMm,
                "thicknessMm", thicknessMm, "voltageV", voltageV);
        boolean fanSpec = sizeMm != null || thicknessMm != null || voltageV != null;
        if (!fanSpec && blankToNull(component) == null && blankToNull(category) == null) {
            trace.fail("findProductsUsingComponent", args, null, "No part described.");
            return Map.of("error", "Describe the part: give component words, a category or a fan size.");
        }
        return run("findProductsUsingComponent", args, () -> {
            Map<String, String> fanAttributes = new LinkedHashMap<>();
            if (sizeMm != null) {
                fanAttributes.put("size_mm", sizeMm.toString());
            }
            if (thicknessMm != null) {
                fanAttributes.put("thickness_mm", thicknessMm.toString());
            }
            if (voltageV != null) {
                fanAttributes.put("voltage_v", voltageV.toString());
            }
            // "fan" with a size is just the spec; other words narrow the part down by name.
            String words = fanSpec && component != null && AssistantQueries.searchWords(component).stream()
                    .allMatch(w -> w.equals("fan") || w.equals("case") || w.matches("[0-9x.]+(mm|v)?"))
                    ? null : component;
            String partCategory = fanSpec && category == null && words == null ? "FAN" : category;
            Map<Long, String> components = queries.findComponents(words, partCategory, fanAttributes);

            List<UsageRow> withFans = fanSpec ? queries.productsWithIncludedFans(sizeMm, thicknessMm, voltageV)
                    : List.of();
            // Our own pre-built PCs first: directly, or through a case or cooler that comes with the fan.
            List<UsageRow> users = new ArrayList<>(queries.prebuiltsContaining(components.keySet()));
            users.addAll(queries.prebuiltsContaining(withFans.stream().map(UsageRow::id).toList()));
            users.addAll(withFans);

            Map<Long, UsageRow> unique = new LinkedHashMap<>();
            users.forEach(u -> unique.putIfAbsent(u.id(), u));
            List<UsageRow> rows = unique.values().stream().limit(USAGE_LIMIT).toList();
            long prebuiltCount = unique.values().stream().filter(u -> u.category().equals("PREBUILT")).count();
            List<ResultItem> items = rows.stream()
                    .map(u -> new ResultItem("product", u.id(), u.name(), u.category() + " · " + u.via(), List.of()))
                    .toList();
            trace.record("findProductsUsingComponent", args, null, items, rows.size());
            return Map.of(
                    "matchingParts", components.size(),
                    "totalProductsUsingIt", unique.size(),
                    "ofWhichPrebuiltPcs", prebuiltCount,
                    "productsUsingIt", rows.stream()
                            .map(u -> ordered("name", u.name(), "category", u.category(), "how", u.via())).toList());
        });
    }

    @Tool(name = "runSql", description = """
            Run one read-only PostgreSQL SELECT. Use only when the other tools cannot answer, e.g. totals, rankings, \
            counts, suppliers, deliveries, stock movements or a customer's details. Tables:
            """ + SQL_SCHEMA + """

            Match names loosely, e.g. supplier.name ILIKE '%gryphon%', never with =. \
            Money is EUR; total_gross and line_total include 20 % VAT. Specs are in product.attributes \
            (e.g. attributes->>'color'). To make results clickable, select ids as product_id, customer_id, \
            invoice_id, supplier_id or delivery_id together with a name. At most 50 rows are returned.""")
    public Object runSql(@ToolParam(description = "One SELECT statement") String sql) {
        Map<String, Object> args = args();
        String statement;
        try {
            statement = ReadOnlySql.normalize(sql);
        } catch (IllegalArgumentException e) {
            trace.fail("runSql", args, sql, e.getMessage());
            return Map.of("error", e.getMessage());
        }
        return run("runSql", args, statement, () -> {
            List<Map<String, Object>> rows = readOnlySql.query(statement);
            trace.record("runSql", args, statement, SqlResultItems.from(rows), rows.size());
            trace.table(rows);
            return Map.of("rowCount", rows.size(), "rows", rows);
        });
    }

    @Tool(name = "openPage", description = """
            Open a page of the ERP on the user's screen with its filters set, so the user sees the full list. Use \
            when the user asks to show, open, list or go to something, e.g. 'show me the unpaid invoices', 'open \
            low-stock graphics cards', 'deliveries from Gryphon this month', 'take me to receive a delivery'. Set \
            only the filters the user asked for. You do not see the page's rows.""")
    public Object openPage(
            @ToolParam(description = "The page: " + PageLinks.PAGES
                    + " (receive-delivery is the form for entering a supplier delivery)") String page,
            @ToolParam(required = false, description = "List search text, e.g. a product, customer, supplier or "
                    + "invoice name or number. Not for categories, statuses or dates.") String search,
            @ToolParam(required = false, description = "products only. Category code: " + CATEGORY_CODES)
            String category,
            @ToolParam(required = false, description = "products only. true = only products at or below their "
                    + "reorder level (low stock)") Boolean lowStock,
            @ToolParam(required = false, description = "products only. prebuilt = our pre-built PCs, parts = "
                    + "everything else") String productType,
            @ToolParam(required = false, description = "customers only. BUSINESS or INDIVIDUAL") String customerType,
            @ToolParam(required = false, description = "invoices only. OPEN (unpaid) or PAID") String invoiceStatus,
            @ToolParam(required = false, description = "invoices, deliveries, stock-movements only. today, 7d, 30d "
                    + "or 12m (the last 7 days, 30 days or 12 months)") String period,
            @ToolParam(required = false, description = "deliveries only. The supplier's name") String supplier,
            @ToolParam(required = false, description = "stock-movements only. in (deliveries), out (sales) or "
                    + "assembly") String movementKind) {
        Map<String, Object> args = args("page", page, "search", search, "category", category, "lowStock", lowStock,
                "productType", productType, "customerType", customerType, "invoiceStatus", invoiceStatus,
                "period", period, "supplier", supplier, "movementKind", movementKind);
        return run("openPage", args, () -> {
            PageLinks.Result link = pageLinks.build(new PageLinks.Request(page, search, category, lowStock,
                    productType, customerType, invoiceStatus, period, supplier, movementKind));
            trace.navigate(link.navigation());
            trace.record("openPage", args, null, List.of(), 0);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("opened", link.navigation().label());
            if (!link.ignored().isEmpty()) {
                result.put("ignoredFilters", link.ignored());
            }
            result.put("note", "The page is now open on the user's screen. You cannot see its rows: tell the user "
                    + "in one sentence what you opened, without naming rows or counting them.");
            return result;
        });
    }

    static final String CATEGORY_CODES = "CPU, GPU, MOBO, RAM, SSD, HDD, PSU, CASE, FAN, COOLER, MONITOR, KEYBOARD, "
            + "MOUSE, MOUSEPAD, HEADSET, WEBCAM, NETWORK, CABLE, EXTSTORAGE, SOFTWARE, ACCESSORY, PREBUILT";

    private static final String CATEGORY_HELP = "Category code: " + CATEGORY_CODES
            + ". CASE = computer cases, FAN = case fans, PREBUILT = our own pre-built PCs.";

    private static final String ATTRIBUTES_HELP = """
            Spec filters as key=value, comma separated, e.g. 'size_mm=120, voltage_v=12'. Keys: fans size_mm, \
            thickness_mm, voltage_v, rgb; cases form_factor, fan_size_mm, fan_count; CPUs socket, cores; GPUs \
            chipset, memory_gb; RAM capacity_gb, memory_type, speed_mts; PSUs wattage_w, efficiency; storage \
            capacity_gb, interface; monitors size_inch, refresh_hz, resolution.""";

    private Object run(String tool, Map<String, Object> args, Supplier<Object> body) {
        return run(tool, args, null, body);
    }

    private Object run(String tool, Map<String, Object> args, String sql, Supplier<Object> body) {
        if (trace.limitReached()) {
            return Map.of("error", "Tool call limit reached. Answer now with what you already found.");
        }
        log.info("Assistant tool {} {}{}", tool, args, sql == null ? "" : " " + sql.replaceAll("\\s+", " "));
        try {
            return body.get();
        } catch (RuntimeException e) {
            String message = rootMessage(e);
            log.warn("Assistant tool {} failed: {}", tool, message);
            trace.fail(tool, args, sql, message);
            return Map.of("error", message);
        }
    }

    /** aroundDaysAgo wins over withinLastDays, which wins over explicit dates. */
    private LocalDate[] dateRange(Integer aroundDaysAgo, Integer withinLastDays, String dateFrom, String dateTo) {
        if (aroundDaysAgo != null && aroundDaysAgo >= 0) {
            int margin = Math.max(4, Math.round(aroundDaysAgo * 0.25f));
            LocalDate to = today.minusDays(aroundDaysAgo - margin);
            return new LocalDate[] {today.minusDays(aroundDaysAgo + margin), to.isAfter(today) ? today : to};
        }
        if (withinLastDays != null && withinLastDays >= 0) {
            return new LocalDate[] {today.minusDays(withinLastDays), today};
        }
        return new LocalDate[] {parseDate(dateFrom), parseDate(dateTo)};
    }

    private static LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Dates must look like 2026-11-20, not '" + text + "'.");
        }
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    private static String rootMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage() == null ? root.getClass().getSimpleName() : root.getMessage();
        return message.lines().findFirst().orElse(message);
    }

    /** A mutable map of argument name -> value, in the order given; values may be null. */
    private static Map<String, Object> args(Object... keysAndValues) {
        return ordered(keysAndValues);
    }

    private static Map<String, Object> ordered(Object... keysAndValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }
}

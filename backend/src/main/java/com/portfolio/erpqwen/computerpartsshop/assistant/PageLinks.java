package com.portfolio.erpqwen.computerpartsshop.assistant;

import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.Navigation;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantQueries.Named;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Turns the model's openPage arguments into a link to one of the app's pages, with the
 * filters that page understands (the list pages keep their filters in the URL). The model's
 * wording is loose ("unpaid", "last month", "graphics cards"), so values are mapped to the
 * page's own; a value that cannot be mapped is an error the model sees and can fix.
 */
final class PageLinks {

    /** What the model asked for. Any field may be null. */
    record Request(String page, String search, String category, Boolean lowStock, String productType,
            String customerType, String invoiceStatus, String period, String supplier, String movementKind) {
    }

    /** The link, plus the filters that were given but do not exist on that page. */
    record Result(Navigation navigation, List<String> ignored) {
    }

    static final String PAGES = "products, customers, suppliers, invoices, deliveries, stock-movements, overview, "
            + "receive-delivery";

    private final Function<String, List<Named>> categories;
    private final Function<String, List<Named>> suppliers;

    PageLinks(Function<String, List<Named>> categories, Function<String, List<Named>> suppliers) {
        this.categories = categories;
        this.suppliers = suppliers;
    }

    Result build(Request r) {
        String page = blankToNull(r.page()) == null ? pageFromFilters(r) : page(r.page());
        Map<String, String> query = new LinkedHashMap<>();
        List<String> label = new ArrayList<>();
        List<String> ignored = new ArrayList<>();
        Filters f = new Filters(page, ignored);

        String search = blankToNull(r.search());
        if (search != null) {
            if (f.allowed("search", search, "products", "customers", "suppliers", "invoices", "deliveries",
                    "stock-movements")) {
                query.put("search", search);
                label.add("\u201c" + search + "\u201d");
            }
        }
        if (f.allowed("category", r.category(), "products")) {
            Named category = single(categories.apply(r.category().trim()), "category", r.category(),
                    "Use a category code: " + AssistantTools.CATEGORY_CODES + ".");
            query.put("category", category.key());
            label.add(category.name());
        }
        if (Boolean.TRUE.equals(r.lowStock()) && f.allowed("lowStock", "true", "products")) {
            query.put("stock", "low");
            label.add("low stock");
        }
        if (f.allowed("productType", r.productType(), "products")) {
            String type = choice(r.productType(), "productType", "prebuilt or parts",
                    Map.of("pre", "prebuilt", "part", "parts", "component", "parts"));
            query.put("type", type);
            label.add(type.equals("prebuilt") ? "pre-built PCs" : "parts");
        }
        if (f.allowed("customerType", r.customerType(), "customers")) {
            String type = choice(r.customerType(), "customerType", "BUSINESS or INDIVIDUAL",
                    Map.of("bus", "BUSINESS", "compan", "BUSINESS", "firm", "BUSINESS", "indiv", "INDIVIDUAL",
                            "person", "INDIVIDUAL", "private", "INDIVIDUAL", "consumer", "INDIVIDUAL"));
            query.put("type", type);
            label.add(type.equals("BUSINESS") ? "businesses" : "individuals");
        }
        if (f.allowed("invoiceStatus", r.invoiceStatus(), "invoices")) {
            String status = invoiceStatus(r.invoiceStatus());
            query.put("status", status);
            label.add(status.equals("OPEN") ? "unpaid" : "paid");
        }
        if (f.allowed("period", r.period(), "invoices", "deliveries", "stock-movements")) {
            String period = period(r.period());
            query.put("period", period);
            label.add(PERIOD_LABELS.get(period));
        }
        if (f.allowed("supplier", r.supplier(), "deliveries")) {
            Named supplier = single(suppliers.apply(r.supplier()), "supplier", r.supplier(),
                    "Give a word from the supplier's name.");
            query.put("supplier", supplier.key());
            label.add(supplier.name());
        }
        if (f.allowed("movementKind", r.movementKind(), "stock-movements")) {
            String kind = movementKind(r.movementKind());
            query.put("kind", kind);
            label.add(MOVEMENT_LABELS.get(kind));
        }

        String title = PAGE_TITLES.get(page);
        String text = label.isEmpty() ? title : title + " \u00b7 " + String.join(" \u00b7 ", label);
        return new Result(new Navigation(PAGE_PATHS.get(page), query, text), ignored);
    }

    /** Tracks which filters apply to the chosen page; the others are reported back as ignored. */
    private record Filters(String page, List<String> ignored) {
        boolean allowed(String name, String value, String... pages) {
            if (value == null || value.isBlank()) {
                return false;
            }
            if (List.of(pages).contains(page)) {
                return true;
            }
            ignored.add(name + " (only on " + String.join(", ", pages) + ")");
            return false;
        }
    }

    private static final Map<String, String> PAGE_PATHS = Map.of(
            "overview", "/",
            "products", "/products",
            "customers", "/customers",
            "suppliers", "/suppliers",
            "invoices", "/invoices",
            "deliveries", "/deliveries",
            "stock-movements", "/stock-movements",
            "receive-delivery", "/deliveries/new");

    private static final Map<String, String> PAGE_TITLES = Map.of(
            "overview", "Overview",
            "products", "Products",
            "customers", "Customers",
            "suppliers", "Suppliers",
            "invoices", "Sales invoices",
            "deliveries", "Supplier deliveries",
            "stock-movements", "Stock movements",
            "receive-delivery", "Receive delivery");

    private static final Map<String, String> PERIOD_LABELS = Map.of(
            "today", "today", "7d", "last 7 days", "30d", "last 30 days", "12m", "last 12 months");

    private static final Map<String, String> MOVEMENT_LABELS = Map.of(
            "in", "deliveries in", "out", "sales out", "assembly", "assembly");

    /** The model sometimes leaves out the page; the filters it set usually say which one it meant. */
    private static String pageFromFilters(Request r) {
        if (blankToNull(r.category()) != null || Boolean.TRUE.equals(r.lowStock())
                || blankToNull(r.productType()) != null) {
            return "products";
        }
        if (blankToNull(r.invoiceStatus()) != null) {
            return "invoices";
        }
        if (blankToNull(r.supplier()) != null) {
            return "deliveries";
        }
        if (blankToNull(r.movementKind()) != null) {
            return "stock-movements";
        }
        if (blankToNull(r.customerType()) != null) {
            return "customers";
        }
        return page(null);
    }

    static String page(String text) {
        String p = normalize(text);
        if (p.isEmpty()) {
            throw new IllegalArgumentException("Say which page to open: " + PAGES + ".");
        }
        if (p.contains("receive") || p.contains("new-delivery") || p.contains("enter-delivery")) {
            return "receive-delivery";
        }
        if (p.contains("movement") || p.equals("stock")) {
            return "stock-movements";
        }
        if (p.contains("invoice") || p.equals("sales")) {
            return "invoices";
        }
        if (p.contains("deliver")) {
            return "deliveries";
        }
        if (p.contains("product") || p.contains("catalog")) {
            return "products";
        }
        if (p.contains("customer")) {
            return "customers";
        }
        if (p.contains("supplier")) {
            return "suppliers";
        }
        if (p.contains("overview") || p.contains("home") || p.contains("dashboard")) {
            return "overview";
        }
        throw new IllegalArgumentException("Unknown page '" + text + "'. Pages: " + PAGES + ".");
    }

    static String period(String text) {
        String p = normalize(text).replaceFirst("^(the-)?(last|past|previous|this)-", "");
        if (p.contains("today") || p.equals("0d") || p.equals("1d")) {
            return "today";
        }
        if (p.equals("7d") || p.contains("week") || p.startsWith("7")) {
            return "7d";
        }
        if (p.equals("30d") || p.contains("month") && !p.startsWith("12") || p.startsWith("30")) {
            return "30d";
        }
        if (p.equals("12m") || p.contains("year") || p.startsWith("12") || p.startsWith("365")) {
            return "12m";
        }
        throw new IllegalArgumentException("Unknown period '" + text + "'. Use today, 7d, 30d or 12m.");
    }

    static String invoiceStatus(String text) {
        String s = normalize(text);
        if (s.contains("unpaid") || s.contains("open") || s.contains("outstanding") || s.contains("due")) {
            return "OPEN";
        }
        if (s.contains("paid")) {
            return "PAID";
        }
        throw new IllegalArgumentException("Unknown invoiceStatus '" + text + "'. Use OPEN (unpaid) or PAID.");
    }

    static String movementKind(String text) {
        String k = normalize(text);
        if (k.contains("assembl")) {
            return "assembly";
        }
        if (k.equals("in") || k.contains("deliver") || k.contains("incoming") || k.contains("receiv")) {
            return "in";
        }
        if (k.equals("out") || k.contains("sale") || k.contains("sold") || k.contains("outgoing")) {
            return "out";
        }
        throw new IllegalArgumentException("Unknown movementKind '" + text + "'. Use in, out or assembly.");
    }

    private static String choice(String text, String name, String allowed, Map<String, String> prefixes) {
        String value = normalize(text);
        return prefixes.entrySet().stream()
                .filter(e -> value.contains(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown " + name + " '" + text + "'. Use " + allowed + "."));
    }

    private static Named single(List<Named> matches, String what, String text, String hint) {
        if (matches.isEmpty()) {
            throw new IllegalArgumentException("No " + what + " matches '" + text + "'. " + hint);
        }
        if (matches.size() > 1) {
            throw new IllegalArgumentException("Several " + what + "s match '" + text + "': "
                    + String.join(", ", matches.stream().map(Named::name).toList()) + ". Be more specific.");
        }
        return matches.getFirst();
    }

    private static String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s_]+", "-");
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}

package com.portfolio.erpqwen.computerpartsshop.assistant;

import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.EntityRef;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.ResultItem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Turns rows of model-written SQL into clickable result cards. A row becomes a card when it
 * has an id column the UI can link to (invoice_id, product_id, ..., or a plain id next to
 * invoice_number, sku, customer_number, ...).
 */
final class SqlResultItems {

    /** Link type -> id column, most specific first: a sale row links to its invoice. */
    private static final Map<String, String> ID_COLUMNS = new LinkedHashMap<>();
    /** Link type -> columns that name it, best first. */
    private static final Map<String, List<String>> LABEL_COLUMNS = Map.of(
            "invoice", List.of("invoice_number"),
            "delivery", List.of("delivery_number"),
            "product", List.of("product_name", "product", "name", "sku"),
            "customer", List.of("customer_name", "customer", "name", "customer_number"),
            "supplier", List.of("supplier_name", "supplier", "name"));
    /** A column that, next to a plain "id", tells which table the id belongs to. */
    private static final Map<String, String> MARKER_COLUMNS = Map.of(
            "invoice_number", "invoice",
            "delivery_number", "delivery",
            "sku", "product",
            "customer_number", "customer");

    static {
        ID_COLUMNS.put("invoice", "invoice_id");
        ID_COLUMNS.put("delivery", "delivery_id");
        ID_COLUMNS.put("product", "product_id");
        ID_COLUMNS.put("customer", "customer_id");
        ID_COLUMNS.put("supplier", "supplier_id");
    }

    private SqlResultItems() {
    }

    static List<ResultItem> from(List<Map<String, Object>> rows) {
        List<ResultItem> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Long> refs = refs(row);
            if (refs.isEmpty()) {
                continue;
            }
            Map.Entry<String, Long> main = refs.entrySet().iterator().next();
            String title = label(row, main.getKey(), main.getValue());
            List<EntityRef> related = refs.entrySet().stream().skip(1)
                    .map(e -> new EntityRef(e.getKey(), e.getValue(), label(row, e.getKey(), e.getValue())))
                    .toList();
            String subtitle = row.entrySet().stream()
                    .filter(e -> e.getValue() != null && !e.getKey().equals("id") && !e.getKey().endsWith("_id"))
                    .map(e -> String.valueOf(e.getValue()))
                    .filter(value -> !value.equals(title) && related.stream().noneMatch(r -> r.label().equals(value)))
                    .limit(4)
                    .collect(Collectors.joining(" · "));
            items.add(new ResultItem(main.getKey(), main.getValue(), title, subtitle, related));
        }
        return items;
    }

    /** The linkable ids in a row, by type. */
    private static Map<String, Long> refs(Map<String, Object> row) {
        Map<String, Long> refs = new LinkedHashMap<>();
        ID_COLUMNS.forEach((type, column) -> {
            if (row.get(column) instanceof Number id) {
                refs.put(type, id.longValue());
            }
        });
        if (row.get("id") instanceof Number id) {
            MARKER_COLUMNS.entrySet().stream()
                    .filter(e -> row.containsKey(e.getKey()))
                    .findFirst()
                    .ifPresent(e -> refs.putIfAbsent(e.getValue(), id.longValue()));
        }
        // An invoice line or delivery line: link the document first.
        Map<String, Long> ordered = new LinkedHashMap<>();
        ID_COLUMNS.keySet().stream().filter(refs::containsKey).forEach(type -> ordered.put(type, refs.get(type)));
        return ordered;
    }

    private static String label(Map<String, Object> row, String type, long id) {
        return LABEL_COLUMNS.get(type).stream()
                .map(row::get)
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .findFirst()
                .orElse(type + " #" + id);
    }
}

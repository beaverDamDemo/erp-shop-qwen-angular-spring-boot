package com.portfolio.erpqwen.computerpartsshop.assistant;

import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.Navigation;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.ResultItem;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.TableData;
import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantDtos.ToolStep;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Records what the tools did during one question: every call with its arguments, and the
 * records each call found. One instance per question, never shared between requests.
 */
final class AssistantTrace {

    /** A small model can keep calling tools; after this many calls the tools refuse. */
    static final int MAX_STEPS = 6;

    private final List<ToolStep> steps = new ArrayList<>();
    private final List<List<ResultItem>> stepResults = new ArrayList<>();
    private TableData table;
    private Navigation navigation;

    /** Keeps the page the model asked to open; the last one wins. */
    synchronized void navigate(Navigation navigation) {
        this.navigation = navigation;
    }

    synchronized Navigation navigation() {
        return navigation;
    }

    synchronized boolean limitReached() {
        return steps.size() >= MAX_STEPS;
    }

    synchronized void record(String tool, Map<String, Object> arguments, String sql, List<ResultItem> results,
            int rowCount) {
        steps.add(new ToolStep(tool, withoutNulls(arguments), sql, rowCount, null));
        stepResults.add(dedupe(results));
    }

    synchronized void fail(String tool, Map<String, Object> arguments, String sql, String error) {
        steps.add(new ToolStep(tool, withoutNulls(arguments), sql, 0, error));
        stepResults.add(List.of());
    }

    /** Keeps the rows of a SQL query, so the UI can show them as a table. */
    synchronized void table(List<Map<String, Object>> rows) {
        if (rows.isEmpty()) {
            return;
        }
        List<String> columns = List.copyOf(rows.getFirst().keySet());
        // ArrayList, not List.copyOf: SQL values can be null.
        table = new TableData(columns, rows.stream().<List<Object>>map(row -> new ArrayList<>(row.values())).toList());
    }

    synchronized TableData table() {
        return table;
    }

    synchronized List<ToolStep> steps() {
        return List.copyOf(steps);
    }

    /**
     * The records to show: those of the last call that found anything. Earlier calls are
     * usually lookups on the way (e.g. finding the product before searching its sales).
     */
    synchronized List<ResultItem> results() {
        for (int i = stepResults.size() - 1; i >= 0; i--) {
            if (!stepResults.get(i).isEmpty()) {
                return stepResults.get(i);
            }
        }
        return List.of();
    }

    private static List<ResultItem> dedupe(List<ResultItem> items) {
        Map<String, ResultItem> unique = new LinkedHashMap<>();
        for (ResultItem item : items) {
            // Two lines of one invoice are two cards (same invoice, different product).
            unique.putIfAbsent(item.type() + ":" + item.id() + ":" + item.subtitle(), item);
        }
        return List.copyOf(unique.values());
    }

    private static Map<String, Object> withoutNulls(Map<String, Object> arguments) {
        Map<String, Object> copy = new LinkedHashMap<>();
        arguments.forEach((key, value) -> {
            if (value != null && !(value instanceof String s && s.isBlank())) {
                copy.put(key, value);
            }
        });
        return copy;
    }
}

package com.portfolio.erpqwen.computerpartsshop.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.portfolio.erpqwen.computerpartsshop.assistant.AssistantQueries.Named;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PageLinksTest {

    private final PageLinks links = new PageLinks(
            text -> text.equalsIgnoreCase("gpu") || text.toLowerCase().contains("graphics")
                    ? List.of(new Named("GPU", "Graphics cards")) : List.of(),
            text -> text.toLowerCase().contains("gryphon")
                    ? List.of(new Named("7", "Gryphon Components Wholesale GmbH")) : List.of());

    private PageLinks.Result build(String page, String search, String category, Boolean lowStock,
            String productType, String customerType, String invoiceStatus, String period, String supplier,
            String movementKind) {
        return links.build(new PageLinks.Request(page, search, category, lowStock, productType, customerType,
                invoiceStatus, period, supplier, movementKind));
    }

    @Test
    void lowStockGraphicsCards() {
        PageLinks.Result result = build("products", null, "graphics cards", true, null, null, null, null, null, null);
        assertEquals("/products", result.navigation().path());
        assertEquals(Map.of("category", "GPU", "stock", "low"), result.navigation().queryParams());
        assertEquals("Products · Graphics cards · low stock", result.navigation().label());
    }

    @Test
    void unpaidInvoicesLastMonth() {
        PageLinks.Result result = build("sales invoices", "Kestrel", null, null, null, null, "unpaid", "last month",
                null, null);
        assertEquals("/invoices", result.navigation().path());
        assertEquals(Map.of("search", "Kestrel", "status", "OPEN", "period", "30d"),
                result.navigation().queryParams());
    }

    @Test
    void deliveriesFromSupplierUseItsId() {
        PageLinks.Result result = build("deliveries", null, null, null, null, null, null, "7d", "Gryphon", null);
        assertEquals(Map.of("period", "7d", "supplier", "7"), result.navigation().queryParams());
    }

    @Test
    void filtersOfOtherPagesAreIgnored() {
        PageLinks.Result result = build("customers", null, "GPU", null, null, "companies", "PAID", null, null, null);
        assertEquals(Map.of("type", "BUSINESS"), result.navigation().queryParams());
        assertEquals(2, result.ignored().size());
    }

    @Test
    void missingPageComesFromTheFilters() {
        PageLinks.Result result = build(null, null, "GPU", true, null, null, null, null, null, null);
        assertEquals("/products", result.navigation().path());
        assertEquals("/invoices", build(" ", null, null, null, null, null, "OPEN", null, null, null)
                .navigation().path());
        assertThrows(IllegalArgumentException.class,
                () -> build(null, "Kestrel", null, null, null, null, null, null, null, null));
    }

    @Test
    void pagesAndValues() {
        assertEquals("receive-delivery", PageLinks.page("receive delivery"));
        assertEquals("stock-movements", PageLinks.page("stock movements"));
        assertEquals("products", PageLinks.page("low stock products"));
        assertEquals("12m", PageLinks.period("this year"));
        assertEquals("12m", PageLinks.period("last 12 months"));
        assertEquals("7d", PageLinks.period("past week"));
        assertEquals("today", PageLinks.period("today"));
        assertEquals("PAID", PageLinks.invoiceStatus("paid"));
        assertEquals("out", PageLinks.movementKind("sales"));
        assertEquals("in", PageLinks.movementKind("in"));
    }

    @Test
    void unknownValuesAreErrorsTheModelCanRead() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> build("products", null, "spaceships", null, null, null, null, null, null, null));
        assertTrue(e.getMessage().contains("No category matches 'spaceships'"));
        assertThrows(IllegalArgumentException.class, () -> PageLinks.page("weather"));
        assertThrows(IllegalArgumentException.class, () -> PageLinks.period("someday"));
    }
}

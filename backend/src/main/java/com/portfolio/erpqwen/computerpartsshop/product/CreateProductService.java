package com.portfolio.erpqwen.computerpartsshop.product;

import com.portfolio.erpqwen.computerpartsshop.domain.Product;
import com.portfolio.erpqwen.computerpartsshop.domain.ProductRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Quick-creates a product the shop has never stocked, e.g. while receiving a delivery. The product starts
 * with no stock; the delivery that brings it adds the stock.
 */
@Service
public class CreateProductService {

    public record CreateProductRequest(Long categoryId, String brand, String name, BigDecimal price,
            Integer reorderLevel, String description, Long defaultSupplierId, Map<String, Object> attributes) {
    }

    public record Created(long id, String sku, String name) {
    }

    private final ProductRepository products;
    private final JdbcClient jdbc;
    private final JsonMapper json;

    CreateProductService(ProductRepository products, JdbcClient jdbc, JsonMapper json) {
        this.products = products;
        this.jdbc = jdbc;
        this.json = json;
    }

    @Transactional
    public Created create(CreateProductRequest r) {
        if (r.categoryId() == null) {
            throw badRequest("Choose a category.");
        }
        String categoryCode = jdbc.sql("SELECT code FROM category WHERE id = :id")
                .param("id", r.categoryId()).query(String.class).optional()
                .orElseThrow(() -> badRequest("Category " + r.categoryId() + " does not exist."));
        if ("PREBUILT".equals(categoryCode)) {
            throw badRequest("Pre-built PCs are assembled in-house and cannot be created here.");
        }
        String brand = required(r.brand(), "brand", 100);
        String name = required(r.name(), "name", 200);
        if (r.price() == null || r.price().signum() < 0 || r.price().compareTo(new BigDecimal("99999999.99")) > 0) {
            throw badRequest("Enter a retail price of 0 or more.");
        }
        int reorderLevel = r.reorderLevel() == null ? 0 : r.reorderLevel();
        if (reorderLevel < 0 || reorderLevel > 10_000) {
            throw badRequest("The reorder level must be between 0 and 10,000.");
        }
        if (r.defaultSupplierId() != null && jdbc.sql("SELECT count(*) FROM supplier WHERE id = :id")
                .param("id", r.defaultSupplierId()).query(Long.class).single() == 0) {
            throw badRequest("Supplier " + r.defaultSupplierId() + " does not exist.");
        }
        boolean nameTaken = jdbc.sql("SELECT count(*) FROM product WHERE lower(name) = lower(:name)")
                .param("name", name).query(Long.class).single() > 0;
        if (nameTaken) {
            throw badRequest("A product called \"" + name + "\" already exists; search for it instead.");
        }

        Product product = new Product(nextSku(r.categoryId(), categoryCode), name, brand, r.categoryId(),
                r.defaultSupplierId(), blankToNull(r.description()), r.price().setScale(2, RoundingMode.HALF_UP),
                reorderLevel, json.writeValueAsString(cleanAttributes(r.attributes())), Instant.now());
        products.save(product);
        return new Created(product.getId(), product.getSku(), product.getName());
    }

    /** MC-<category code>-<next number in that category>, like the existing catalog. */
    private String nextSku(long categoryId, String categoryCode) {
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtext('product_sku'))").query().listOfRows();
        Integer last = jdbc.sql("SELECT max(substring(sku FROM '[0-9]+$')::int) FROM product WHERE category_id = :id")
                .param("id", categoryId).query(Integer.class).single();
        return "MC-" + categoryCode + "-" + String.format("%04d", (last == null ? 0 : last) + 1);
    }

    /** Keeps attributes with a key and a value; keys become lower_snake_case like the seeded ones. */
    private static Map<String, Object> cleanAttributes(Map<String, Object> attributes) {
        Map<String, Object> clean = new LinkedHashMap<>();
        if (attributes == null) {
            return clean;
        }
        attributes.forEach((key, value) -> {
            if (key == null || key.isBlank() || value == null || value.toString().isBlank()) {
                return;
            }
            String k = key.trim().toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
            if (!k.isEmpty()) {
                clean.put(k, value instanceof String s ? s.trim() : value);
            }
        });
        if (clean.size() > 30) {
            throw badRequest("At most 30 attributes.");
        }
        return clean;
    }

    private static String required(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw badRequest("Enter the " + field + ".");
        }
        if (value.trim().length() > maxLength) {
            throw badRequest("The " + field + " can be at most " + maxLength + " characters.");
        }
        return value.trim();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}

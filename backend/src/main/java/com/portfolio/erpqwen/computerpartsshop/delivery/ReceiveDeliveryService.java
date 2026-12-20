package com.portfolio.erpqwen.computerpartsshop.delivery;

import com.portfolio.erpqwen.computerpartsshop.domain.Product;
import com.portfolio.erpqwen.computerpartsshop.domain.ProductRepository;
import com.portfolio.erpqwen.computerpartsshop.domain.StockMovement;
import com.portfolio.erpqwen.computerpartsshop.domain.StockMovementRepository;
import com.portfolio.erpqwen.computerpartsshop.domain.SupplierDelivery;
import com.portfolio.erpqwen.computerpartsshop.domain.SupplierDeliveryRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Receives goods from a supplier: saves the delivery, raises each product's stock and writes one
 * stock movement per line, all in one transaction.
 */
@Service
public class ReceiveDeliveryService {

    public record LineRequest(Long productId, Integer quantity, BigDecimal unitCost) {
    }

    public record ReceiveRequest(Long supplierId, LocalDate deliveryDate, String supplierReference,
            List<LineRequest> lines) {
    }

    public record Received(long id, String deliveryNumber) {
    }

    private final SupplierDeliveryRepository deliveries;
    private final ProductRepository products;
    private final StockMovementRepository movements;
    private final JdbcClient jdbc;
    private final Clock clock;

    ReceiveDeliveryService(SupplierDeliveryRepository deliveries, ProductRepository products,
            StockMovementRepository movements, JdbcClient jdbc) {
        this.deliveries = deliveries;
        this.products = products;
        this.movements = movements;
        this.jdbc = jdbc;
        // The shop runs locally, so the machine's time zone decides what "today" is.
        this.clock = Clock.systemDefaultZone();
    }

    @Transactional
    public Received receive(ReceiveRequest request, String username) {
        validate(request);
        Instant now = clock.instant();

        // Lock and check the products first: stock changes must not interleave with another receipt.
        Set<Long> productIds = request.lines().stream().map(LineRequest::productId).collect(Collectors.toSet());
        Map<Long, Product> byId = products.lockForStockChange(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        for (LineRequest line : request.lines()) {
            Product p = byId.get(line.productId());
            if (p == null) {
                throw badRequest("Product " + line.productId() + " does not exist.");
            }
            if (p.isPrebuilt()) {
                throw badRequest(p.getName() + " is a pre-built PC; those are assembled in-house, not delivered.");
            }
        }

        SupplierDelivery delivery = new SupplierDelivery(nextDeliveryNumber(), request.supplierId(),
                request.deliveryDate(), blankToNull(request.supplierReference()), username, now);
        for (LineRequest line : request.lines()) {
            delivery.addLine(line.productId(), line.quantity(), line.unitCost().setScale(2, RoundingMode.HALF_UP));
        }
        deliveries.saveAndFlush(delivery);

        for (LineRequest line : request.lines()) {
            Product p = byId.get(line.productId());
            int stockAfter = p.changeStock(line.quantity());
            movements.save(StockMovement.delivery(p.getId(), line.quantity(), stockAfter, delivery.getId(), now));
        }
        return new Received(delivery.getId(), delivery.getDeliveryNumber());
    }

    private void validate(ReceiveRequest r) {
        if (r.supplierId() == null) {
            throw badRequest("Choose the supplier.");
        }
        boolean supplierExists = jdbc.sql("SELECT count(*) FROM supplier WHERE id = :id")
                .param("id", r.supplierId()).query(Long.class).single() > 0;
        if (!supplierExists) {
            throw badRequest("Supplier " + r.supplierId() + " does not exist.");
        }
        if (r.deliveryDate() == null) {
            throw badRequest("Enter the delivery date.");
        }
        if (r.deliveryDate().isAfter(LocalDate.now(clock))) {
            throw badRequest("The delivery date cannot be in the future.");
        }
        if (r.supplierReference() != null && r.supplierReference().length() > 50) {
            throw badRequest("The supplier reference can be at most 50 characters.");
        }
        if (r.lines() == null || r.lines().isEmpty()) {
            throw badRequest("Add at least one product.");
        }
        Set<Long> seen = new HashSet<>();
        for (LineRequest line : r.lines()) {
            if (line.productId() == null) {
                throw badRequest("Every line needs a product.");
            }
            if (!seen.add(line.productId())) {
                throw badRequest("A product appears on two lines; put its whole quantity on one line.");
            }
            if (line.quantity() == null || line.quantity() < 1 || line.quantity() > 10_000) {
                throw badRequest("Quantities must be whole numbers from 1 to 10,000.");
            }
            if (line.unitCost() == null || line.unitCost().signum() < 0
                    || line.unitCost().compareTo(new BigDecimal("99999999.99")) > 0) {
                throw badRequest("Every line needs a purchase price of 0 or more.");
            }
        }
    }

    /** DEL-<year>-<running number>, the same scheme as the seeded history. */
    private String nextDeliveryNumber() {
        // Serializes number generation between concurrent receipts until this transaction ends.
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtext('supplier_delivery_number'))").query().listOfRows();
        Integer last = jdbc.sql("SELECT max(substring(delivery_number FROM '[0-9]+$')::int) FROM supplier_delivery")
                .query(Integer.class).single();
        int next = (last == null ? 0 : last) + 1;
        return "DEL-" + LocalDate.now(clock).getYear() + "-" + String.format("%04d", next);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}

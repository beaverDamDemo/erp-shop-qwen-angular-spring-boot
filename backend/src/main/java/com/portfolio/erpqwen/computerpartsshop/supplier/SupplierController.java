package com.portfolio.erpqwen.computerpartsshop.supplier;

import com.portfolio.erpqwen.computerpartsshop.supplier.SupplierDtos.SupplierDelivery;
import com.portfolio.erpqwen.computerpartsshop.supplier.SupplierDtos.SupplierProduct;
import com.portfolio.erpqwen.computerpartsshop.supplier.SupplierDtos.SupplierSummary;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierQueries queries;

    SupplierController(SupplierQueries queries) {
        this.queries = queries;
    }

    @GetMapping
    public List<SupplierSummary> list() {
        return queries.list();
    }

    @GetMapping("/{id}")
    public SupplierSummary detail(@PathVariable long id) {
        return queries.detail(id).orElseThrow(() -> notFound(id));
    }

    @GetMapping("/{id}/deliveries")
    public List<SupplierDelivery> deliveries(@PathVariable long id) {
        requireSupplier(id);
        return queries.deliveries(id);
    }

    /** Products this supplier has delivered, one row per product. */
    @GetMapping("/{id}/products")
    public List<SupplierProduct> products(@PathVariable long id) {
        requireSupplier(id);
        return queries.products(id);
    }

    private void requireSupplier(long id) {
        if (!queries.exists(id)) {
            throw notFound(id);
        }
    }

    private static ResponseStatusException notFound(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier " + id + " not found");
    }
}

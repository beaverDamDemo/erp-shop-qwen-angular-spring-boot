package com.portfolio.erpqwen.computerpartsshop.customer;

import com.portfolio.erpqwen.computerpartsshop.customer.CustomerDtos.CustomerInvoice;
import com.portfolio.erpqwen.computerpartsshop.customer.CustomerDtos.CustomerProduct;
import com.portfolio.erpqwen.computerpartsshop.customer.CustomerDtos.CustomerSummary;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerQueries queries;

    CustomerController(CustomerQueries queries) {
        this.queries = queries;
    }

    @GetMapping
    public List<CustomerSummary> list() {
        return queries.list();
    }

    @GetMapping("/{id}")
    public CustomerSummary detail(@PathVariable long id) {
        return queries.detail(id).orElseThrow(() -> notFound(id));
    }

    @GetMapping("/{id}/invoices")
    public List<CustomerInvoice> invoices(@PathVariable long id) {
        requireCustomer(id);
        return queries.invoices(id);
    }

    /** Products the customer bought, one row per product. */
    @GetMapping("/{id}/products")
    public List<CustomerProduct> products(@PathVariable long id) {
        requireCustomer(id);
        return queries.products(id);
    }

    private void requireCustomer(long id) {
        if (!queries.exists(id)) {
            throw notFound(id);
        }
    }

    private static ResponseStatusException notFound(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer " + id + " not found");
    }
}

package com.portfolio.erpqwen.computerpartsshop.product;

import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.BomLink;
import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.CategoryItem;
import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.ProductDelivery;
import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.ProductDetail;
import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.ProductListItem;
import com.portfolio.erpqwen.computerpartsshop.product.ProductDtos.ProductSale;
import com.portfolio.erpqwen.computerpartsshop.product.ProductQueries.ProductFilter;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ProductController {

    private final ProductQueries queries;

    ProductController(ProductQueries queries) {
        this.queries = queries;
    }

    @GetMapping("/categories")
    public List<CategoryItem> categories() {
        return queries.categories();
    }

    @GetMapping("/products")
    public List<ProductListItem> list(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean lowStock,
            @RequestParam(required = false) Boolean prebuilt) {
        return queries.list(new ProductFilter(category, search, lowStock, prebuilt));
    }

    @GetMapping("/products/{id}")
    public ProductDetail detail(@PathVariable long id) {
        return queries.detail(id).orElseThrow(() -> notFound(id));
    }

    @GetMapping("/products/{id}/deliveries")
    public List<ProductDelivery> deliveries(@PathVariable long id) {
        requireProduct(id);
        return queries.deliveries(id);
    }

    @GetMapping("/products/{id}/sales")
    public List<ProductSale> sales(@PathVariable long id) {
        requireProduct(id);
        return queries.sales(id);
    }

    /** Components of a pre-built PC; empty for an ordinary part. */
    @GetMapping("/products/{id}/parts")
    public List<BomLink> parts(@PathVariable long id) {
        requireProduct(id);
        return queries.parts(id);
    }

    /** Pre-built PCs that use this part; empty for a pre-built PC. */
    @GetMapping("/products/{id}/used-in")
    public List<BomLink> usedIn(@PathVariable long id) {
        requireProduct(id);
        return queries.usedIn(id);
    }

    private void requireProduct(long id) {
        if (!queries.exists(id)) {
            throw notFound(id);
        }
    }

    private static ResponseStatusException notFound(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Product " + id + " not found");
    }
}

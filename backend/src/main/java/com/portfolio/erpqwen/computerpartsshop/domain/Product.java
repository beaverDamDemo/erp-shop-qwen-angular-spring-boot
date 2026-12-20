package com.portfolio.erpqwen.computerpartsshop.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A product the shop sells. Written when a product is quick-created and when its stock changes. */
@Entity
@Table(name = "product")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "product_seq")
    @SequenceGenerator(name = "product_seq", sequenceName = "product_id_seq", allocationSize = 1)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String sku;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 100)
    private String brand;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "default_supplier_id")
    private Long defaultSupplierId;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "stock_on_hand", nullable = false)
    private int stockOnHand;

    @Column(name = "reorder_level", nullable = false)
    private int reorderLevel;

    @Column(name = "is_prebuilt", nullable = false)
    private boolean prebuilt;

    @Column(nullable = false)
    private boolean active = true;

    /** JSON object text; kept as a string so no JSON library mapping is involved. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String attributes = "{}";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Product() {
    }

    public Product(String sku, String name, String brand, Long categoryId, Long defaultSupplierId, String description,
            BigDecimal price, int reorderLevel, String attributes, Instant createdAt) {
        this.sku = sku;
        this.name = name;
        this.brand = brand;
        this.categoryId = categoryId;
        this.defaultSupplierId = defaultSupplierId;
        this.description = description;
        this.price = price;
        this.reorderLevel = reorderLevel;
        this.attributes = attributes;
        this.createdAt = createdAt;
    }

    /** Adds (or with a negative amount removes) stock and returns the new stock on hand. */
    public int changeStock(int amount) {
        stockOnHand += amount;
        return stockOnHand;
    }

    public Long getId() { return id; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public boolean isPrebuilt() { return prebuilt; }
    public boolean isActive() { return active; }
    public int getStockOnHand() { return stockOnHand; }
}

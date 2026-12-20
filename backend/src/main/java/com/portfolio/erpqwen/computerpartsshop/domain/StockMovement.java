package com.portfolio.erpqwen.computerpartsshop.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Instant;

/** One change of stock. Inserted only; the ledger is never edited. */
@Entity
@Table(name = "stock_movement")
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "stock_movement_seq")
    @SequenceGenerator(name = "stock_movement_seq", sequenceName = "stock_movement_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "movement_type", nullable = false, length = 20)
    private String movementType;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "stock_after", nullable = false)
    private int stockAfter;

    @Column(name = "reference_type", length = 30)
    private String referenceType;

    @Column(name = "reference_id")
    private Long referenceId;

    @Column(length = 200)
    private String note;

    @Column(name = "moved_at", nullable = false)
    private Instant movedAt;

    protected StockMovement() {
    }

    /** Goods received with a supplier delivery. */
    public static StockMovement delivery(Long productId, int quantity, int stockAfter, Long deliveryId, Instant at) {
        StockMovement m = new StockMovement();
        m.productId = productId;
        m.movementType = "DELIVERY";
        m.quantity = quantity;
        m.stockAfter = stockAfter;
        m.referenceType = "SUPPLIER_DELIVERY";
        m.referenceId = deliveryId;
        m.movedAt = at;
        return m;
    }
}

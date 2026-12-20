package com.portfolio.erpqwen.computerpartsshop.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(name = "supplier_delivery_line", uniqueConstraints = @UniqueConstraint(columnNames = {"delivery_id", "line_no"}))
public class SupplierDeliveryLine {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "supplier_delivery_line_seq")
    @SequenceGenerator(name = "supplier_delivery_line_seq", sequenceName = "supplier_delivery_line_id_seq",
            allocationSize = 1)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delivery_id", nullable = false)
    private SupplierDelivery delivery;

    @Column(name = "line_no", nullable = false)
    private int lineNo;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(nullable = false)
    private int quantity;

    /** Purchase price per unit in EUR excluding VAT. */
    @Column(name = "unit_cost", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitCost;

    protected SupplierDeliveryLine() {
    }

    SupplierDeliveryLine(SupplierDelivery delivery, int lineNo, Long productId, int quantity, BigDecimal unitCost) {
        this.delivery = delivery;
        this.lineNo = lineNo;
        this.productId = productId;
        this.quantity = quantity;
        this.unitCost = unitCost;
    }

    public Long getProductId() { return productId; }
    public int getQuantity() { return quantity; }
}

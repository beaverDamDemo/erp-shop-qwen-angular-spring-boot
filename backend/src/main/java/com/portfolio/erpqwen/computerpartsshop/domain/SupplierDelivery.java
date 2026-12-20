package com.portfolio.erpqwen.computerpartsshop.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Goods received from a supplier, with its lines. */
@Entity
@Table(name = "supplier_delivery")
public class SupplierDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "supplier_delivery_seq")
    @SequenceGenerator(name = "supplier_delivery_seq", sequenceName = "supplier_delivery_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "delivery_number", nullable = false, unique = true, length = 30)
    private String deliveryNumber;

    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;

    @Column(name = "delivery_date", nullable = false)
    private LocalDate deliveryDate;

    @Column(name = "supplier_reference", length = 50)
    private String supplierReference;

    @Column(name = "received_by", nullable = false, length = 50)
    private String receivedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "delivery", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNo")
    private List<SupplierDeliveryLine> lines = new ArrayList<>();

    protected SupplierDelivery() {
    }

    public SupplierDelivery(String deliveryNumber, Long supplierId, LocalDate deliveryDate, String supplierReference,
            String receivedBy, Instant createdAt) {
        this.deliveryNumber = deliveryNumber;
        this.supplierId = supplierId;
        this.deliveryDate = deliveryDate;
        this.supplierReference = supplierReference;
        this.receivedBy = receivedBy;
        this.createdAt = createdAt;
    }

    public SupplierDeliveryLine addLine(Long productId, int quantity, BigDecimal unitCost) {
        SupplierDeliveryLine line = new SupplierDeliveryLine(this, lines.size() + 1, productId, quantity, unitCost);
        lines.add(line);
        return line;
    }

    public Long getId() { return id; }
    public String getDeliveryNumber() { return deliveryNumber; }
    public List<SupplierDeliveryLine> getLines() { return lines; }
}

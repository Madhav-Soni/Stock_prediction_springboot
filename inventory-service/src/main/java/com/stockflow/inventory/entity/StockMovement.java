package com.stockflow.inventory.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stock_movements",
        indexes = @Index(name = "idx_movements_product_created", columnList = "product_id, created_at"))
public class StockMovement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private MovementType type;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "quantity_after", nullable = false)
    private int quantityAfter;

    @Column(length = 255)
    private String reason;

    @Column(name = "performed_by", nullable = false, length = 190)
    private String performedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    protected StockMovement() {
        // Required by JPA.
    }

    public StockMovement(Product product, MovementType type, int quantity, int quantityAfter,
                         String reason, String performedBy) {
        this.product = product;
        this.type = type;
        this.quantity = quantity;
        this.quantityAfter = quantityAfter;
        this.reason = reason;
        this.performedBy = performedBy;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public MovementType getType() { return type; }
    public int getQuantity() { return quantity; }
    public int getQuantityAfter() { return quantityAfter; }
    public String getReason() { return reason; }
    public String getPerformedBy() { return performedBy; }
    public Instant getCreatedAt() { return createdAt; }
}

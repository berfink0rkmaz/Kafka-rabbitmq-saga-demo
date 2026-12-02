package com.example.order.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    private UUID id;
    private String productId;
    private int quantity;
    private BigDecimal amount;
    private String customerEmail;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @Version
    private long version;

    private String cancelReason;
    private Instant createdAt;

    protected Order() {
    }

    public Order(String productId, int quantity, BigDecimal amount, String customerEmail) {
        this.id = UUID.randomUUID();
        this.productId = productId;
        this.quantity = quantity;
        this.amount = amount;
        this.customerEmail = customerEmail;
        this.status = OrderStatus.PENDING;
        this.createdAt = Instant.now();
    }

    /** Sadece PENDING sipariş onaylanır. Değişiklik olduysa true döner. */
    public boolean confirm() {
        if (status != OrderStatus.PENDING) {
            return false;
        }
        status = OrderStatus.CONFIRMED;
        return true;
    }

    /** Sadece PENDING sipariş iptal edilir. Değişiklik olduysa true döner. */
    public boolean cancel(String reason) {
        if (status != OrderStatus.PENDING) {
            return false;
        }
        status = OrderStatus.CANCELLED;
        cancelReason = reason;
        return true;
    }

    public UUID getId() {
        return id;
    }

    public String getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

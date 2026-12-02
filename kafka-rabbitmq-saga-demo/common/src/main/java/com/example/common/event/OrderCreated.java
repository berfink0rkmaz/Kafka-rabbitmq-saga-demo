package com.example.common.event;

import java.math.BigDecimal;
import java.util.UUID;

/** order-service -> inventory-service (Kafka: order-created) */
public record OrderCreated(
        UUID eventId,
        UUID orderId,
        String productId,
        int quantity,
        BigDecimal amount,
        String customerEmail) implements DomainEvent {

    public static OrderCreated of(UUID orderId, String productId, int quantity,
                                  BigDecimal amount, String customerEmail) {
        return new OrderCreated(UUID.randomUUID(), orderId, productId, quantity, amount, customerEmail);
    }
}

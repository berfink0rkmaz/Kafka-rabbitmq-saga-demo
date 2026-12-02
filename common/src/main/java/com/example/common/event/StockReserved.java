package com.example.common.event;

import java.math.BigDecimal;
import java.util.UUID;

/** inventory-service -> payment-service (Kafka: stock-reserved) */
public record StockReserved(
        UUID eventId,
        UUID orderId,
        BigDecimal amount,
        String customerEmail) implements DomainEvent {

    public static StockReserved of(UUID orderId, BigDecimal amount, String customerEmail) {
        return new StockReserved(UUID.randomUUID(), orderId, amount, customerEmail);
    }
}

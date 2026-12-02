package com.example.common.event;

import java.util.UUID;

/** inventory-service -> order-service (Kafka: stock-rejected) */
public record StockRejected(
        UUID eventId,
        UUID orderId,
        String reason) implements DomainEvent {

    public static StockRejected of(UUID orderId, String reason) {
        return new StockRejected(UUID.randomUUID(), orderId, reason);
    }
}

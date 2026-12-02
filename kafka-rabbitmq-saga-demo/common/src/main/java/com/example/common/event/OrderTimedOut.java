package com.example.common.event;

import java.util.UUID;

/** order-service -> inventory-service (Kafka: order-timed-out). Zaman aşımına uğrayan sipariş. */
public record OrderTimedOut(UUID eventId, UUID orderId, String reason) implements DomainEvent {

    public static OrderTimedOut of(UUID orderId, String reason) {
        return new OrderTimedOut(UUID.randomUUID(), orderId, reason);
    }
}
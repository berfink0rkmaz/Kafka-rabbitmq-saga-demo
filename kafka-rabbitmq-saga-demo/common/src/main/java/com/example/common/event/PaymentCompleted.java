package com.example.common.event;

import java.util.UUID;

/** payment-service -> order-service (Kafka: payment-completed) */
public record PaymentCompleted(
        UUID eventId,
        UUID orderId) implements DomainEvent {

    public static PaymentCompleted of(UUID orderId) {
        return new PaymentCompleted(UUID.randomUUID(), orderId);
    }
}

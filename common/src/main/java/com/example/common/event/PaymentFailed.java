package com.example.common.event;

import java.util.UUID;

/**
 * payment-service -> order-service VE inventory-service (Kafka: payment-failed)
 * Aynı olayı iki servis dinler: order siparişi iptal eder, inventory stoğu geri bırakır (telafi).
 */
public record PaymentFailed(
        UUID eventId,
        UUID orderId,
        String reason) implements DomainEvent {

    public static PaymentFailed of(UUID orderId, String reason) {
        return new PaymentFailed(UUID.randomUUID(), orderId, reason);
    }
}

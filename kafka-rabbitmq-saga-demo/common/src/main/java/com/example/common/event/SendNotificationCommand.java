package com.example.common.event;

import java.util.UUID;

/**
 * order-service -> notification-service (RabbitMQ: notification.queue)
 * Bu bir "olay" değil "komut"tur: "şu kişiye şu e-postayı gönder".
 */
public record SendNotificationCommand(
        UUID eventId,
        UUID orderId,
        String email,
        String subject,
        String message) implements DomainEvent {

    public static SendNotificationCommand of(UUID orderId, String email, String subject, String message) {
        return new SendNotificationCommand(UUID.randomUUID(), orderId, email, subject, message);
    }
}

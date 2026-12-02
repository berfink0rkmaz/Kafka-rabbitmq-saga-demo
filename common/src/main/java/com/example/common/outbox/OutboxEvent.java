package com.example.common.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Outbox tablosunun satırı: "bu mesajı broker'a göndermem gerekiyor" kaydı.
 * İş verisiyle AYNI transaction'da yazılır, sonra OutboxRelay broker'a taşır.
 */
@Entity
@Table(name = "outbox_event")
public class OutboxEvent {

    @Id
    private UUID id;                 // = olayın eventId'si

    private String aggregateId;      // orderId
    private String eventType;        // ör. "OrderCreated"

    @Enumerated(EnumType.STRING)
    private Destination destination; // KAFKA | RABBITMQ

    private String target;           // Kafka: topic adı, RabbitMQ: exchange adı
    private String messageKey;       // Kafka: mesaj key'i (orderId), RabbitMQ: routing key

    @Column(columnDefinition = "text")
    private String payload;          // JSON

    private Instant createdAt;
    private Instant publishedAt;     // null = henüz gönderilmedi

    protected OutboxEvent() {
    }

    public OutboxEvent(UUID id, String aggregateId, String eventType, Destination destination,
                       String target, String messageKey, String payload) {
        this.id = id;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.destination = destination;
        this.target = target;
        this.messageKey = messageKey;
        this.payload = payload;
        this.createdAt = Instant.now();
    }

    public void markPublished() {
        this.publishedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getAggregateId() {
        return aggregateId;
    }

    public String getEventType() {
        return eventType;
    }

    public Destination getDestination() {
        return destination;
    }

    public String getTarget() {
        return target;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public String getPayload() {
        return payload;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }
}

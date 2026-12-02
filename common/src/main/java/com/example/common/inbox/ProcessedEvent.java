package com.example.common.inbox;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** "Bu olayı daha önce işledim" kaydı (inbox). eventId primary key olduğu için aynı olay iki kez yazılamaz. */
@Entity
@Table(name = "processed_event")
public class ProcessedEvent {

    @Id
    private UUID eventId;
    private Instant processedAt;

    protected ProcessedEvent() {
    }

    public ProcessedEvent(UUID eventId) {
        this.eventId = eventId;
        this.processedAt = Instant.now();
    }

    public UUID getEventId() {
        return eventId;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }
}

package com.example.common.outbox;

import com.example.common.event.DomainEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * İş kodunun kullandığı giriş noktası: "bu olayı yayınla" der.
 * Broker'a hemen göndermez, outbox tablosuna yazar. MANDATORY: çağıran kodun zaten bir
 * transaction içinde olmasını zorunlu kılar; böylece iş verisi ve mesaj birlikte kaydolur ya da hiç kaydolmaz.
 */
@Service
public class OutboxService {

    private final OutboxRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publishToKafka(String topic, DomainEvent event) {
        String key = event.orderId().toString(); // aynı sipariş hep aynı partition'a gider -> sıra korunur
        repository.save(new OutboxEvent(event.eventId(), key, event.getClass().getSimpleName(),
                Destination.KAFKA, topic, key, toJson(event)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publishToRabbit(String exchange, String routingKey, DomainEvent event) {
        repository.save(new OutboxEvent(event.eventId(), event.orderId().toString(), event.getClass().getSimpleName(),
                Destination.RABBITMQ, exchange, routingKey, toJson(event)));
    }

    private String toJson(Object event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize event", e);
        }
    }
}

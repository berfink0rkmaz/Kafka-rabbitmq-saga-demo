package com.example.common.outbox;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class KafkaOutboxSender implements OutboxSender {

    private final KafkaTemplate<String, String> kafkaTemplate;

    public KafkaOutboxSender(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public boolean supports(Destination destination) {
        return destination == Destination.KAFKA;
    }

    @Override
    public void send(OutboxEvent event) throws Exception {
        // get(): Kafka "aldım" diyene kadar bekle. Onay gelmeden kayıt "gönderildi" işaretlenmez.
        kafkaTemplate.send(event.getTarget(), event.getMessageKey(), event.getPayload())
                .get(10, TimeUnit.SECONDS);
    }
}

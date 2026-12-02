package com.example.order.messaging;

import com.example.common.outbox.Destination;
import com.example.common.outbox.OutboxEvent;
import com.example.common.outbox.OutboxSender;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/** Outbox kayıtlarından RABBITMQ olanları RabbitMQ'ya gönderir (Kafka tarafını common'daki KafkaOutboxSender yapar). */
@Component
public class RabbitOutboxSender implements OutboxSender {

    private final RabbitTemplate rabbitTemplate;

    public RabbitOutboxSender(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public boolean supports(Destination destination) {
        return destination == Destination.RABBITMQ;
    }

    @Override
    public void send(OutboxEvent event) {
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setMessageId(event.getId().toString());
        props.setDeliveryMode(MessageDeliveryMode.PERSISTENT); // broker yeniden başlasa da mesaj diskte durur
        Message message = new Message(event.getPayload().getBytes(StandardCharsets.UTF_8), props);

        rabbitTemplate.invoke(ops -> {
            ops.send(event.getTarget(), event.getMessageKey(), message);
            ops.waitForConfirmsOrDie(5_000); // publisher confirm: RabbitMQ "aldım" demeden devam etme
            return true;
        });
    }
}

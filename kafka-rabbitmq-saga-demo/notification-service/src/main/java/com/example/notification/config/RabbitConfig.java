package com.example.notification.config;

import com.example.common.messaging.Messaging;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** order-service'teki topolojinin aynısı (argümanlar birebir aynı olmalı, yoksa RabbitMQ hata verir). */
@Configuration
public class RabbitConfig {

    @Bean
    public DirectExchange notificationExchange() {
        return new DirectExchange(Messaging.NOTIFICATION_EXCHANGE);
    }

    @Bean
    public DirectExchange notificationDeadLetterExchange() {
        return new DirectExchange(Messaging.NOTIFICATION_DLX);
    }

    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(Messaging.NOTIFICATION_QUEUE)
                .ttl(Messaging.NOTIFICATION_TTL_MS)
                .deadLetterExchange(Messaging.NOTIFICATION_DLX)
                .deadLetterRoutingKey(Messaging.NOTIFICATION_DLQ)
                .build();
    }

    @Bean
    public Queue notificationDeadLetterQueue() {
        return QueueBuilder.durable(Messaging.NOTIFICATION_DLQ).build();
    }

    @Bean
    public Binding notificationBinding() {
        return BindingBuilder.bind(notificationQueue())
                .to(notificationExchange()).with(Messaging.NOTIFICATION_ROUTING_KEY);
    }

    @Bean
    public Binding notificationDeadLetterBinding() {
        return BindingBuilder.bind(notificationDeadLetterQueue())
                .to(notificationDeadLetterExchange()).with(Messaging.NOTIFICATION_DLQ);
    }

    /** Gelen JSON mesajı listener'daki parametre tipine (SendNotificationCommand) çevirir. */
    @Bean
    public MessageConverter messageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}

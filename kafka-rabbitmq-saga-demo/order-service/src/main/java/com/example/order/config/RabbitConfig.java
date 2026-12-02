package com.example.order.config;

import com.example.common.messaging.Messaging;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topolojinin aynısı notification-service'te de tanımlıdır (deklarasyon idempotenttir, argümanlar aynı olmalı).
 * Neden burada da? Kuyruk yokken gönderilen mesaj sessizce çöpe gider. Yayıncı da kuyruğu garantiye alır.
 */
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
                .ttl(Messaging.NOTIFICATION_TTL_MS)                 // süresi dolan mesaj ölü sayılır
                .deadLetterExchange(Messaging.NOTIFICATION_DLX)     // ölü mesaj buraya gider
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
}

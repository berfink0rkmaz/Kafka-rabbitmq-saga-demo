package com.example.common.kafka;

import com.example.common.messaging.Messaging;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import java.util.stream.Stream;

@Configuration
public class KafkaCommonConfig {

    /** Her saga topic'i ve onun Dead Letter Topic'i (<topic>.DLT). DLT, orijinaliyle aynı partition sayısında olmalı. */
    @Bean
    public KafkaAdmin.NewTopics sagaTopics() {
        NewTopic[] topics = Stream.of(
                        Messaging.ORDER_CREATED,
                        Messaging.STOCK_RESERVED,
                        Messaging.STOCK_REJECTED,
                        Messaging.PAYMENT_COMPLETED,
                        Messaging.PAYMENT_FAILED,
                        Messaging.ORDER_TIMED_OUT)
                .flatMap(topic -> Stream.of(topic, topic + ".DLT"))
                .map(name -> TopicBuilder.name(name).partitions(3).replicas(1).build())
                .toArray(NewTopic[]::new);
        return new KafkaAdmin.NewTopics(topics);
    }

    /**
     * Listener hata fırlatırsa 1 sn arayla 3 kez tekrar dener (retry).
     * Hâlâ başarısızsa mesajı <topic>.DLT'ye taşır ve sıradaki mesaja geçer; tek bozuk mesaj partition'ı tıkamaz.
     */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
        DefaultErrorHandler handler = new DefaultErrorHandler(
                new DeadLetterPublishingRecoverer(template), new FixedBackOff(1000L, 3L));
        // Bozuk JSON tekrar denemekle düzelmez: beklemeden DLT'ye gönder.
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        return handler;
    }
}

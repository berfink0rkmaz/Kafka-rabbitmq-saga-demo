package com.example.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

// common modülünün TAMAMINI taramıyoruz: orada Kafka/outbox sınıfları var ve bu serviste Kafka yok.
// Sadece inbox paketini alıyoruz (InboxService, ProcessedEvent, ProcessedEventRepository).
@SpringBootApplication(scanBasePackages = {"com.example.notification", "com.example.common.inbox"})
@EntityScan("com.example.common.inbox")
@EnableJpaRepositories("com.example.common.inbox")
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
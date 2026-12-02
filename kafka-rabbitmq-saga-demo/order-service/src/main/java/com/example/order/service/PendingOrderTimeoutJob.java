package com.example.order.service;


import com.example.common.event.OrderTimedOut;
import com.example.common.event.SendNotificationCommand;
import com.example.common.messaging.Messaging;
import com.example.common.outbox.OutboxService;
import com.example.order.domain.Order;
import com.example.order.domain.OrderStatus;
import com.example.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Component
public class PendingOrderTimeoutJob {

    private static final Logger log = LoggerFactory.getLogger(PendingOrderTimeoutJob.class);

    private final OrderRepository orderRepository;
    private final OutboxService outbox;
    private final Duration timeout;

    public PendingOrderTimeoutJob(OrderRepository orderRepository, OutboxService outbox,
                                  @Value("${order.timeout.minutes:10}") long timeoutMinutes) {
        this.orderRepository = orderRepository;
        this.outbox = outbox;
        this.timeout = Duration.ofMinutes(timeoutMinutes);
    }

    @Scheduled(fixedDelayString = "${order.timeout.check-interval-ms:60000}")
    @Transactional
    public void cancelStuckOrders() {
        Instant threshold = Instant.now().minus(timeout);
        for (Order order : orderRepository.findByStatusAndCreatedAtBefore(OrderStatus.PENDING, threshold)) {
            String reason = "Timeout: saga did not complete within " + timeout.toMinutes() + " minutes";
            if (order.cancel(reason)) {
                // 1) inventory-service stoğu geri bıraksın (telafi)
                outbox.publishToKafka(Messaging.ORDER_TIMED_OUT, OrderTimedOut.of(order.getId(), reason));
                // 2) müşteriye haber ver
                outbox.publishToRabbit(Messaging.NOTIFICATION_EXCHANGE, Messaging.NOTIFICATION_ROUTING_KEY,
                        SendNotificationCommand.of(order.getId(), order.getCustomerEmail(),
                                "Siparişiniz iptal edildi",
                                "Siparişiniz zamanında tamamlanamadığı için iptal edildi."));
                log.warn("Order {} CANCELLED by timeout", order.getId());
            }
        }
    }
}

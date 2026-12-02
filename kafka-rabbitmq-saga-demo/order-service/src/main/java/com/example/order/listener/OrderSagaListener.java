package com.example.order.listener;

import com.example.common.event.PaymentCompleted;
import com.example.common.event.PaymentFailed;
import com.example.common.event.SendNotificationCommand;
import com.example.common.event.StockRejected;
import com.example.common.inbox.InboxService;
import com.example.common.json.EventJson;
import com.example.common.messaging.Messaging;
import com.example.common.outbox.OutboxService;
import com.example.order.domain.Order;
import com.example.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Saga'nın sonuç tarafı: diğer servislerin Kafka olaylarını dinler, siparişin durumunu günceller
 * ve müşteriye e-posta GÖREVİ (RabbitMQ) gönderir.
 *
 * Her listener: (1) inbox ile duplicate kontrolü, (2) iş, (3) outbox yazımı, hepsi TEK transaction'da.
 */
@Component
public class OrderSagaListener {

    private static final Logger log = LoggerFactory.getLogger(OrderSagaListener.class);

    private final OrderRepository orderRepository;
    private final InboxService inbox;
    private final OutboxService outbox;
    private final EventJson json;

    public OrderSagaListener(OrderRepository orderRepository, InboxService inbox,
                             OutboxService outbox, EventJson json) {
        this.orderRepository = orderRepository;
        this.inbox = inbox;
        this.outbox = outbox;
        this.json = json;
    }

    @KafkaListener(topics = Messaging.PAYMENT_COMPLETED)
    @Transactional
    public void onPaymentCompleted(String payload) {
        PaymentCompleted event = json.read(payload, PaymentCompleted.class);
        if (!inbox.markIfNew(event.eventId())) {
            log.info("Duplicate event {} ignored", event.eventId());
            return;
        }
        Order order = findOrder(event.orderId());
        if (order.confirm()) {
            log.info("Order {} CONFIRMED", order.getId());
            notifyCustomer(order, "Siparişiniz onaylandı",
                    "Siparişiniz alındı ve ödemeniz başarıyla tamamlandı.");
        }
    }

    @KafkaListener(topics = Messaging.STOCK_REJECTED)
    @Transactional
    public void onStockRejected(String payload) {
        StockRejected event = json.read(payload, StockRejected.class);
        if (!inbox.markIfNew(event.eventId())) {
            log.info("Duplicate event {} ignored", event.eventId());
            return;
        }
        cancel(event.orderId(), event.reason());
    }

    @KafkaListener(topics = Messaging.PAYMENT_FAILED)
    @Transactional
    public void onPaymentFailed(String payload) {
        PaymentFailed event = json.read(payload, PaymentFailed.class);
        if (!inbox.markIfNew(event.eventId())) {
            log.info("Duplicate event {} ignored", event.eventId());
            return;
        }
        cancel(event.orderId(), event.reason());
    }

    private void cancel(UUID orderId, String reason) {
        Order order = findOrder(orderId);
        if (order.cancel(reason)) {
            log.warn("Order {} CANCELLED: {}", order.getId(), reason);
            notifyCustomer(order, "Siparişiniz iptal edildi", "Siparişiniz iptal edildi. Neden: " + reason);
        }
    }

    private Order findOrder(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalStateException("Order not found: " + orderId));
    }

    /** E-posta bir "görev"dir: RabbitMQ kuyruğuna (outbox üzerinden) bırakılır. */
    private void notifyCustomer(Order order, String subject, String message) {
        outbox.publishToRabbit(Messaging.NOTIFICATION_EXCHANGE, Messaging.NOTIFICATION_ROUTING_KEY,
                SendNotificationCommand.of(order.getId(), order.getCustomerEmail(), subject, message));
    }
}

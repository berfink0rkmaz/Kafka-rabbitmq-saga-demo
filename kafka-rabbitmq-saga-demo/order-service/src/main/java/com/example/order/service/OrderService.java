package com.example.order.service;

import com.example.common.event.OrderCreated;
import com.example.common.messaging.Messaging;
import com.example.common.outbox.OutboxService;
import com.example.order.domain.Order;
import com.example.order.dto.CreateOrderRequest;
import com.example.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final OutboxService outbox;

    public OrderService(OrderRepository orderRepository, OutboxService outbox) {
        this.orderRepository = orderRepository;
        this.outbox = outbox;
    }

    /**
     * SAGA'NIN BAŞLANGICI + OUTBOX:
     * Sipariş ve "OrderCreated" mesajı AYNI DB transaction'ında kaydedilir.
     * Mesajı Kafka'ya OutboxRelay taşır. Servis hemen çökse bile mesaj kaybolmaz.
     */
    @Transactional
    public Order create(CreateOrderRequest request) {
        Order order = orderRepository.save(
                new Order(request.productId(), request.quantity(), request.amount(), request.customerEmail()));

        outbox.publishToKafka(Messaging.ORDER_CREATED, OrderCreated.of(
                order.getId(), order.getProductId(), order.getQuantity(), order.getAmount(), order.getCustomerEmail()));

        log.info("Order {} created (PENDING), OrderCreated written to outbox", order.getId());
        return order;
    }
}

package com.example.payment.listener;

import com.example.common.event.PaymentCompleted;
import com.example.common.event.PaymentFailed;
import com.example.common.event.StockReserved;
import com.example.common.inbox.InboxService;
import com.example.common.json.EventJson;
import com.example.common.messaging.Messaging;
import com.example.common.outbox.OutboxService;
import com.example.payment.domain.Payment;
import com.example.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
public class PaymentSagaListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentSagaListener.class);

    private final PaymentRepository paymentRepository;
    private final InboxService inbox;
    private final OutboxService outbox;
    private final EventJson json;
    private final BigDecimal limit;

    public PaymentSagaListener(PaymentRepository paymentRepository, InboxService inbox, OutboxService outbox,
                               EventJson json, @Value("${payment.limit:1000}") BigDecimal limit) {
        this.paymentRepository = paymentRepository;
        this.inbox = inbox;
        this.outbox = outbox;
        this.json = json;
        this.limit = limit;
    }

    /** SAGA ADIMI: ödemeyi al. Başarılıysa PaymentCompleted, değilse PaymentFailed yayınlar. */
    @KafkaListener(topics = Messaging.STOCK_RESERVED)
    @Transactional
    public void onStockReserved(String payload) {
        StockReserved event = json.read(payload, StockReserved.class);
        if (!inbox.markIfNew(event.eventId())) {
            log.info("Duplicate event {} ignored", event.eventId());
            return;
        }

        if (event.amount().compareTo(limit) > 0) {
            String reason = "Amount " + event.amount() + " exceeds limit " + limit;
            paymentRepository.save(Payment.failed(event.orderId(), event.amount(), reason));
            outbox.publishToKafka(Messaging.PAYMENT_FAILED, PaymentFailed.of(event.orderId(), reason));
            log.warn("Payment FAILED for order {}: {}", event.orderId(), reason);
        } else {
            paymentRepository.save(Payment.completed(event.orderId(), event.amount()));
            outbox.publishToKafka(Messaging.PAYMENT_COMPLETED, PaymentCompleted.of(event.orderId()));
            log.info("Payment COMPLETED for order {} ({})", event.orderId(), event.amount());
        }
    }
}

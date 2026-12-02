package com.example.inventory.listener;

import com.example.common.event.OrderCreated;
import com.example.common.event.OrderTimedOut;
import com.example.common.event.PaymentFailed;
import com.example.common.event.StockRejected;
import com.example.common.event.StockReserved;
import com.example.common.inbox.InboxService;
import com.example.common.json.EventJson;
import com.example.common.messaging.Messaging;
import com.example.common.outbox.OutboxService;
import com.example.inventory.domain.Reservation;
import com.example.inventory.domain.Stock;
import com.example.inventory.repository.ReservationRepository;
import com.example.inventory.repository.StockRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class InventorySagaListener {

    private static final Logger log = LoggerFactory.getLogger(InventorySagaListener.class);

    private final StockRepository stockRepository;
    private final ReservationRepository reservationRepository;
    private final InboxService inbox;
    private final OutboxService outbox;
    private final EventJson json;

    public InventorySagaListener(StockRepository stockRepository, ReservationRepository reservationRepository,
                                 InboxService inbox, OutboxService outbox, EventJson json) {
        this.stockRepository = stockRepository;
        this.reservationRepository = reservationRepository;
        this.inbox = inbox;
        this.outbox = outbox;
        this.json = json;
    }

    /** SAGA ADIMI: stok ayır. (Değişmedi) */
    @KafkaListener(topics = Messaging.ORDER_CREATED)
    @Transactional
    public void onOrderCreated(String payload) {
        OrderCreated event = json.read(payload, OrderCreated.class);
        if (!inbox.markIfNew(event.eventId())) {
            log.info("Duplicate event {} ignored", event.eventId());
            return;
        }

        Stock stock = stockRepository.findByProductId(event.productId()).orElse(null);
        if (stock == null) {
            reject(event, "Unknown product: " + event.productId());
            return;
        }
        if (!stock.canFulfill(event.quantity())) {
            reject(event, "Insufficient stock (available=" + stock.getAvailable() + ")");
            return;
        }

        stock.decrease(event.quantity());
        reservationRepository.save(new Reservation(event.orderId(), event.productId(), event.quantity()));
        outbox.publishToKafka(Messaging.STOCK_RESERVED,
                StockReserved.of(event.orderId(), event.amount(), event.customerEmail()));
        log.info("Stock reserved: order={} product={} qty={} remaining={}",
                event.orderId(), event.productId(), event.quantity(), stock.getAvailable());
    }

    private void reject(OrderCreated event, String reason) {
        log.warn("Stock rejected for order {}: {}", event.orderId(), reason);
        outbox.publishToKafka(Messaging.STOCK_REJECTED, StockRejected.of(event.orderId(), reason));
    }

    /** TELAFİ 1: ödeme başarısız oldu. (Artık sadece ortak metodu çağırıyor) */
    @KafkaListener(topics = Messaging.PAYMENT_FAILED)
    @Transactional
    public void onPaymentFailed(String payload) {
        PaymentFailed event = json.read(payload, PaymentFailed.class);
        if (!inbox.markIfNew(event.eventId())) {
            log.info("Duplicate event {} ignored", event.eventId());
            return;
        }
        releaseReservation(event.orderId());
    }


    /** TELAFİ 2 (YENİ): sipariş zaman aşımına uğradı. */
    @KafkaListener(topics = Messaging.ORDER_TIMED_OUT)
    @Transactional
    public void onOrderTimedOut(String payload) {
        OrderTimedOut event = json.read(payload, OrderTimedOut.class);
        if (!inbox.markIfNew(event.eventId())) {
            log.info("Duplicate event {} ignored", event.eventId());
            return;
        }
        releaseReservation(event.orderId());
    }

    /** ORTAK METOT: iki telafi de stoğu bu şekilde geri bırakır. */
    private void releaseReservation(UUID orderId) {
        reservationRepository.findById(orderId).ifPresent(reservation -> {
            if (reservation.release()) {
                stockRepository.findByProductId(reservation.getProductId())
                        .orElseThrow(() -> new IllegalStateException("Stock row missing"))
                        .increase(reservation.getQuantity());
                log.info("Compensation: stock released for order {} (+{} {})",
                        orderId, reservation.getQuantity(), reservation.getProductId());
            }
        });
    }
}
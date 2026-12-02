package com.example.common.messaging;

/** Kafka topic'leri ve RabbitMQ isimleri tek yerde. */
public final class Messaging {

    // ---- Kafka topic'leri (saga olayları) ----
    public static final String ORDER_CREATED = "order-created";
    public static final String ORDER_TIMED_OUT = "order-timed-out";
    public static final String STOCK_RESERVED = "stock-reserved";
    public static final String STOCK_REJECTED = "stock-rejected";
    public static final String PAYMENT_COMPLETED = "payment-completed";
    public static final String PAYMENT_FAILED = "payment-failed";

    // ---- RabbitMQ (bildirim görevleri) ----
    public static final String NOTIFICATION_EXCHANGE = "notification.exchange";
    public static final String NOTIFICATION_ROUTING_KEY = "notification.send";
    public static final String NOTIFICATION_QUEUE = "notification.queue";
    public static final String NOTIFICATION_DLX = "notification.dlx";
    public static final String NOTIFICATION_DLQ = "notification.dlq";

    /** Kuyrukta 5 dakikadan uzun bekleyen bildirim bayatlamış sayılır ve DLQ'ya aktarılır (TTL). */
    public static final int NOTIFICATION_TTL_MS = 300_000;

    private Messaging() {
    }
}

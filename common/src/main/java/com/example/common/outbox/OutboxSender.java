package com.example.common.outbox;

/** Outbox kaydını gerçek broker'a gönderen parça. Her broker için bir uygulama vardır. */
public interface OutboxSender {

    boolean supports(Destination destination);

    /** Broker onayı (ack) gelene kadar bekler; hata olursa exception fırlatır. */
    void send(OutboxEvent event) throws Exception;
}

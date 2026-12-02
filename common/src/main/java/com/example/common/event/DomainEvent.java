package com.example.common.event;

import java.util.UUID;

/**
 * Servisler arasında taşınan her mesajın ortak şekli.
 * eventId  : mesajın benzersiz kimliği. Aynı mesaj iki kez gelirse tekrar işlememek için kullanılır.
 * orderId  : saga'nın kimliği (hangi siparişle ilgili).
 */
public interface DomainEvent {

    UUID eventId();

    UUID orderId();
}

package com.example.common.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Polling publisher: her saniye outbox tablosuna bakar, gönderilmemiş kayıtları broker'a taşır.
 *
 * Teslimat garantisi "at-least-once"tır: mesaj gönderilip işaretleme yapılamadan servis çökerse
 * mesaj tekrar gönderilir. Bu yüzden tüm consumer'lar idempotent olmalıdır (bkz. InboxService).
 */
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    private static final int BATCH_SIZE = 50;

    private final OutboxRepository repository;
    private final List<OutboxSender> senders;

    public OutboxRelay(OutboxRepository repository, List<OutboxSender> senders) {
        this.repository = repository;
        this.senders = senders;
    }

    @Scheduled(fixedDelayString = "${outbox.relay.interval-ms:1000}")
    @Transactional
    public void publishPending() {
        List<OutboxEvent> batch = repository.lockNextBatch(BATCH_SIZE);
        for (OutboxEvent event : batch) {
            OutboxSender sender = senders.stream()
                    .filter(s -> s.supports(event.getDestination()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No sender for " + event.getDestination()));
            try {
                sender.send(event);
                event.markPublished();
                log.info("Outbox -> {} published: {} (order {})",
                        event.getTarget(), event.getEventType(), event.getAggregateId());
            } catch (Exception ex) {
                // Sıra bozulmasın diye durur; bir sonraki turda aynı kayıttan devam eder.
                log.warn("Outbox publish failed for {} ({}), will retry", event.getId(), ex.toString());
                break;
            }
        }
    }

    /** Tablo şişmesin diye 1 günden eski, gönderilmiş kayıtları siler. */
    @Scheduled(fixedDelay = 3_600_000L)
    @Transactional
    public void cleanup() {
        repository.deleteByPublishedAtBefore(Instant.now().minus(1, ChronoUnit.DAYS));
    }
}

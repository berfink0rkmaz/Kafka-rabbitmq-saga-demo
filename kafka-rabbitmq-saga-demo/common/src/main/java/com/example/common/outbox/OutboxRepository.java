package com.example.common.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxRepository extends JpaRepository<OutboxEvent, UUID> {

    /**
     * Gönderilmemiş kayıtları eski olandan başlayarak kilitleyip getirir.
     * FOR UPDATE SKIP LOCKED: servisin iki kopyası çalışsa bile aynı satırı iki relay almaz (PostgreSQL).
     */
    @Query(value = "SELECT * FROM outbox_event WHERE published_at IS NULL "
            + "ORDER BY created_at LIMIT :limit FOR UPDATE SKIP LOCKED", nativeQuery = true)
    List<OutboxEvent> lockNextBatch(@Param("limit") int limit);

    void deleteByPublishedAtBefore(Instant threshold);
}

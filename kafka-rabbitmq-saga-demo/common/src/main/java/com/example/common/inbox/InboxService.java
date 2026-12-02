package com.example.common.inbox;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Idempotent consumer: "bu olayı ilk kez mi görüyorum?" sorusunu cevaplar.
 * Kayıt, iş verisiyle aynı transaction'da yazıldığı için iş yarıda kalırsa kayıt da geri alınır.
 */
@Service
public class  InboxService {

    private final ProcessedEventRepository repository;

    public InboxService(ProcessedEventRepository repository) {
        this.repository = repository;
    }

    /** @return true: olay ilk kez geldi, işlenmeli. false: daha önce işlendi, atla. */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean markIfNew(UUID eventId) {
        if (repository.existsById(eventId)) {
            return false;
        }
        repository.save(new ProcessedEvent(eventId));
        return true;
    }
}

package com.example.notification.listener;

import com.example.common.event.SendNotificationCommand;
import com.example.common.inbox.InboxService;
import com.example.common.messaging.Messaging;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class NotificationListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);

    private final InboxService inbox;

    public NotificationListener(InboxService inbox) {
        this.inbox = inbox;
    }

    /**
     * @Transactional: "işlendi" kaydı ve iş aynı transaction'da. Hata olursa kayıt geri alınır,
     * retry sırasında mesaj baştan işlenebilir.
     */
    @RabbitListener(queues = Messaging.NOTIFICATION_QUEUE)
    @Transactional
    public void handle(SendNotificationCommand command) {
        if (!inbox.markIfNew(command.eventId())) {
            log.info("Duplicate notification {} ignored", command.eventId());
            return;
        }

        log.info("Sending email to {} | subject: {}", command.email(), command.subject());

        // DLQ demosu: adreste "bounce" geçerse hata fırlatır.
        if (command.email().contains("bounce")) {
            throw new IllegalStateException("Simulated email provider failure");
        }

        log.info("Email sent to {} (order {})", command.email(), command.orderId());
    }
}
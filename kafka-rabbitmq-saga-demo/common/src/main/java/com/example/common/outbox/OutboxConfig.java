package com.example.common.outbox;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** OutboxRelay'in @Scheduled ile periyodik çalışabilmesi için. */
@Configuration
@EnableScheduling
public class OutboxConfig {
}

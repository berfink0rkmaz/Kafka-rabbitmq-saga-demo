package com.example.common.outbox;

/** Outbox'taki mesajın gideceği broker. */
public enum Destination {
    KAFKA,
    RABBITMQ
}

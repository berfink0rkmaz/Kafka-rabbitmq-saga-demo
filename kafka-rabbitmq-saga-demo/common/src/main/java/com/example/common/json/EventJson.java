package com.example.common.json;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/** Kafka'dan gelen JSON metnini olay nesnesine çevirir. */
@Component
public class EventJson {

    private final ObjectMapper objectMapper;

    public EventJson(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public <T> T read(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            // Bozuk mesaj tekrar denemekle düzelmez; KafkaCommonConfig bunu doğrudan DLT'ye yollar.
            throw new IllegalArgumentException("Invalid " + type.getSimpleName() + " payload", e);
        }
    }
}

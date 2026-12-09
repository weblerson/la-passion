package io.lapassion.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Map;

/** JSONB serialization helper wrapping Quarkus-managed Jackson ObjectMapper. */
@ApplicationScoped
public class JsonMapCodec {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final ObjectMapper objectMapper;

    @Inject
    public JsonMapCodec(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String toJson(Map<String, Object> map) {
        Map<String, Object> safe = map == null ? Map.of() : map;
        try {
            return objectMapper.writeValueAsString(safe);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Failed to serialize JSONB payload", ex);
        }
    }

    public Map<String, Object> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(json, MAP_TYPE);
            return parsed == null ? Map.of() : Map.copyOf(parsed);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize JSONB column", ex);
        }
    }
}

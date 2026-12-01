package com.vdobrev.novatel.order.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vdobrev.novatel.events.NovatelEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class EventJson {

    private static final Set<String> COMMON_FIELDS = Set.of("type", "eventId", "orderId", "occurredAt");

    private final ObjectMapper objectMapper;

    EventJson(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String write(NovatelEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize " + event.type(), e);
        }
    }

    public NovatelEvent read(String json) {
        try {
            return objectMapper.readValue(json, NovatelEvent.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot read stored event", e);
        }
    }

    public Map<String, String> details(NovatelEvent event) {
        Map<String, Object> fields = objectMapper.convertValue(event, new TypeReference<>() {
        });
        var details = new LinkedHashMap<String, String>();
        fields.forEach((name, value) -> {
            if (!COMMON_FIELDS.contains(name)) {
                details.put(name, String.valueOf(value));
            }
        });
        return details;
    }
}

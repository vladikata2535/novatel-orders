package com.vdobrev.novatel.order.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vdobrev.novatel.events.OrderEvent;
import com.vdobrev.novatel.events.Topics;
import com.vdobrev.novatel.order.persistence.OutboxMessage;
import com.vdobrev.novatel.order.persistence.OutboxRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OutboxWriter {

    private final OutboxRepository outbox;
    private final ObjectMapper objectMapper;

    OutboxWriter(OutboxRepository outbox, ObjectMapper objectMapper) {
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void append(OrderEvent event) {
        outbox.save(new OutboxMessage(
                event.eventId(),
                event.orderId(),
                Topics.ORDERS,
                event.type(),
                toJson(event),
                CorrelationContext.current(),
                event.occurredAt()));
    }

    private String toJson(OrderEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize " + event.type(), e);
        }
    }
}

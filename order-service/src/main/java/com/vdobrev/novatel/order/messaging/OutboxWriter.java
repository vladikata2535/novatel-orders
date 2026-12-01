package com.vdobrev.novatel.order.messaging;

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
    private final EventJson eventJson;

    OutboxWriter(OutboxRepository outbox, EventJson eventJson) {
        this.outbox = outbox;
        this.eventJson = eventJson;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void append(OrderEvent event) {
        outbox.save(new OutboxMessage(
                event.eventId(),
                event.orderId(),
                Topics.ORDERS,
                event.type(),
                eventJson.write(event),
                CorrelationContext.current(),
                event.occurredAt()));
    }
}

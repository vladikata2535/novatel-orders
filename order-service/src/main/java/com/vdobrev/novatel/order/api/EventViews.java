package com.vdobrev.novatel.order.api;

import com.vdobrev.novatel.events.NovatelEvent;
import com.vdobrev.novatel.order.messaging.EventJson;
import org.springframework.stereotype.Component;

@Component
class EventViews {

    private final EventJson eventJson;

    EventViews(EventJson eventJson) {
        this.eventJson = eventJson;
    }

    EventView of(NovatelEvent event) {
        return new EventView(
                event.eventId(),
                event.orderId(),
                event.type(),
                event.source(),
                event.occurredAt(),
                eventJson.details(event));
    }
}

package com.vdobrev.novatel.order.domain;

import com.vdobrev.novatel.events.NovatelEvent;
import com.vdobrev.novatel.order.messaging.EventJson;
import com.vdobrev.novatel.order.persistence.TimelineRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OrderTimeline {

    private final TimelineRepository timeline;
    private final EventJson eventJson;

    OrderTimeline(TimelineRepository timeline, EventJson eventJson) {
        this.timeline = timeline;
        this.eventJson = eventJson;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(NovatelEvent event) {
        timeline.save(new TimelineEntry(
                event.eventId(),
                event.orderId(),
                event.type(),
                event.source(),
                event.occurredAt(),
                eventJson.write(event)));
    }

    @Transactional(readOnly = true)
    public List<NovatelEvent> of(UUID orderId) {
        return timeline.findByOrderIdOrderByOccurredAtAscIdAsc(orderId).stream()
                .map(entry -> eventJson.read(entry.getPayload()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NovatelEvent> recent(int limit) {
        return timeline.findAllByOrderByOccurredAtDescIdDesc(Limit.of(limit)).stream()
                .map(entry -> eventJson.read(entry.getPayload()))
                .toList();
    }
}

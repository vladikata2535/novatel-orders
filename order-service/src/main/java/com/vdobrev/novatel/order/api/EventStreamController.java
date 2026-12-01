package com.vdobrev.novatel.order.api;

import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/events")
class EventStreamController {

    private final LiveEventHub liveEvents;
    private final OrderViews orderViews;

    EventStreamController(LiveEventHub liveEvents, OrderViews orderViews) {
        this.liveEvents = liveEvents;
        this.orderViews = orderViews;
    }

    @GetMapping
    List<EventView> recent() {
        return orderViews.recentEvents();
    }

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter stream() {
        return liveEvents.subscribeToFeed();
    }
}

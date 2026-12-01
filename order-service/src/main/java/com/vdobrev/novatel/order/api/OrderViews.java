package com.vdobrev.novatel.order.api;

import com.vdobrev.novatel.order.api.OrderResponses.OrderDetails;
import com.vdobrev.novatel.order.domain.OrderService;
import com.vdobrev.novatel.order.domain.OrderTimeline;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class OrderViews {

    private static final int RECENT_EVENTS = 50;

    private final OrderService orderService;
    private final OrderTimeline timeline;
    private final EventViews eventViews;

    OrderViews(OrderService orderService, OrderTimeline timeline, EventViews eventViews) {
        this.orderService = orderService;
        this.timeline = timeline;
        this.eventViews = eventViews;
    }

    OrderDetails details(UUID orderId) {
        var order = orderService.find(orderId);
        return OrderResponses.details(order, timeline.of(orderId).stream().map(eventViews::of).toList());
    }

    List<EventView> recentEvents() {
        return timeline.recent(RECENT_EVENTS).stream().map(eventViews::of).toList();
    }
}

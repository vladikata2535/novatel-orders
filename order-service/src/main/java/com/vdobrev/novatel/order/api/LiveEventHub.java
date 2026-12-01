package com.vdobrev.novatel.order.api;

import com.vdobrev.novatel.events.NovatelEvent;
import com.vdobrev.novatel.events.OrderStatusChanged;
import com.vdobrev.novatel.order.config.LiveEventsProperties;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
public class LiveEventHub {

    private final Set<SseEmitter> feed = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Set<SseEmitter>> orderStreams = new ConcurrentHashMap<>();
    private final OrderViews orderViews;
    private final EventViews eventViews;
    private final LiveEventsProperties properties;

    LiveEventHub(OrderViews orderViews, EventViews eventViews, LiveEventsProperties properties) {
        this.orderViews = orderViews;
        this.eventViews = eventViews;
        this.properties = properties;
    }

    SseEmitter subscribeToFeed() {
        var emitter = newEmitter(feed::remove);
        feed.add(emitter);
        return emitter;
    }

    SseEmitter subscribeToOrder(UUID orderId) {
        var snapshot = orderViews.details(orderId);
        var emitter = newEmitter(closed -> orderStreams.computeIfPresent(orderId, (id, emitters) -> {
            emitters.remove(closed);
            return emitters.isEmpty() ? null : emitters;
        }));
        orderStreams.computeIfAbsent(orderId, id -> ConcurrentHashMap.newKeySet()).add(emitter);
        send(emitter, SseEmitter.event().name("order").data(snapshot));
        return emitter;
    }

    @EventListener
    public void onEvent(NovatelEvent event) {
        var view = eventViews.of(event);
        feed.forEach(emitter -> send(emitter, SseEmitter.event().name("event").data(view)));
        var subscribers = orderStreams.get(event.orderId());
        if (event instanceof OrderStatusChanged && subscribers != null) {
            var snapshot = orderViews.details(event.orderId());
            subscribers.forEach(emitter -> send(emitter, SseEmitter.event().name("order").data(snapshot)));
        }
    }

    public void sendHeartbeat() {
        feed.forEach(emitter -> send(emitter, SseEmitter.event().comment("heartbeat")));
        orderStreams.values().forEach(emitters ->
                emitters.forEach(emitter -> send(emitter, SseEmitter.event().comment("heartbeat"))));
    }

    private SseEmitter newEmitter(Consumer<SseEmitter> onClose) {
        var emitter = new SseEmitter(properties.emitterTimeout().toMillis());
        emitter.onCompletion(() -> onClose.accept(emitter));
        emitter.onTimeout(() -> onClose.accept(emitter));
        emitter.onError(error -> onClose.accept(emitter));
        return emitter;
    }

    private static void send(SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            emitter.send(event);
        } catch (IOException | IllegalStateException e) {
            emitter.completeWithError(e);
        }
    }
}

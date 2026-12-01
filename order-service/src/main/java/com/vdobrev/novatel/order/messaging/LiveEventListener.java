package com.vdobrev.novatel.order.messaging;

import com.vdobrev.novatel.events.NovatelEvent;
import com.vdobrev.novatel.events.Topics;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class LiveEventListener {

    private final ApplicationEventPublisher applicationEvents;

    LiveEventListener(ApplicationEventPublisher applicationEvents) {
        this.applicationEvents = applicationEvents;
    }

    @KafkaListener(
            topics = {Topics.ORDERS, Topics.PAYMENTS, Topics.PROVISIONING},
            groupId = "order-service-live-#{T(java.util.UUID).randomUUID()}",
            containerFactory = "liveEventsContainerFactory",
            properties = "auto.offset.reset=latest")
    void onEvent(NovatelEvent event) {
        applicationEvents.publishEvent(event);
    }
}

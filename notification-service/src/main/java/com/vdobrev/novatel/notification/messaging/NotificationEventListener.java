package com.vdobrev.novatel.notification.messaging;

import com.vdobrev.novatel.events.NovatelEvent;
import com.vdobrev.novatel.events.Topics;
import com.vdobrev.novatel.notification.domain.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
class NotificationEventListener {

    private final NotificationService notificationService;

    NotificationEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = {Topics.PAYMENTS, Topics.PROVISIONING})
    void onEvent(NovatelEvent event, Acknowledgment acknowledgment) {
        notificationService.handle(event);
        acknowledgment.acknowledge();
    }
}

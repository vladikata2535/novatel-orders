package com.vdobrev.novatel.notification.domain;

import com.vdobrev.novatel.events.NovatelEvent;
import com.vdobrev.novatel.notification.persistence.NotificationRepository;
import com.vdobrev.novatel.notification.persistence.ProcessedEventRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationComposer composer;
    private final NotificationRepository notifications;
    private final ProcessedEventRepository processedEvents;
    private final Clock clock;

    NotificationService(NotificationComposer composer, NotificationRepository notifications,
                        ProcessedEventRepository processedEvents, Clock clock) {
        this.composer = composer;
        this.notifications = notifications;
        this.processedEvents = processedEvents;
        this.clock = clock;
    }

    @Transactional
    public void handle(NovatelEvent event) {
        var draft = composer.compose(event);
        if (draft.isEmpty()) {
            return;
        }
        var now = clock.instant();
        if (processedEvents.insertIfAbsent(event.eventId(), now) == 0) {
            log.info("Skipping duplicate {} {}", event.type(), event.eventId());
            return;
        }
        var notification = notifications.save(new Notification(
                event.eventId(), event.orderId(), draft.get().channel(), draft.get().recipient(),
                draft.get().message(), now));
        log.info("Sent {} to {}: {}", notification.getChannel(), notification.getRecipient(), notification.getMessage());
    }

    @Transactional(readOnly = true)
    public List<Notification> forOrder(UUID orderId) {
        return notifications.findByOrderIdOrderBySentAtAsc(orderId);
    }
}

package com.vdobrev.novatel.notification.api;

import com.vdobrev.novatel.notification.domain.Channel;
import com.vdobrev.novatel.notification.domain.Notification;
import com.vdobrev.novatel.notification.domain.NotificationService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
class NotificationController {

    record NotificationView(UUID id, UUID orderId, Channel channel, String recipient, String message, Instant sentAt) {

        static NotificationView of(Notification notification) {
            return new NotificationView(
                    notification.getId(),
                    notification.getOrderId(),
                    notification.getChannel(),
                    notification.getRecipient(),
                    notification.getMessage(),
                    notification.getSentAt());
        }
    }

    private final NotificationService notificationService;

    NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    List<NotificationView> forOrder(@RequestParam UUID orderId) {
        return notificationService.forOrder(orderId).stream().map(NotificationView::of).toList();
    }
}

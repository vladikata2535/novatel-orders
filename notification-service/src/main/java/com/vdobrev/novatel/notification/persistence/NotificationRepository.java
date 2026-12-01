package com.vdobrev.novatel.notification.persistence;

import com.vdobrev.novatel.notification.domain.Notification;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    List<Notification> findByOrderIdOrderBySentAtAsc(UUID orderId);
}

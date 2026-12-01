package com.vdobrev.novatel.events;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record OrderStatusChanged(
        UUID eventId,
        UUID orderId,
        Instant occurredAt,
        String previousStatus,
        String status
) implements OrderEvent {

    public OrderStatusChanged {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(previousStatus, "previousStatus");
        Objects.requireNonNull(status, "status");
    }
}

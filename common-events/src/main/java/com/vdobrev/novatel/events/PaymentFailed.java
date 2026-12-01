package com.vdobrev.novatel.events;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PaymentFailed(
        UUID eventId,
        UUID orderId,
        Instant occurredAt,
        String customerId,
        String reason
) implements PaymentEvent {

    public PaymentFailed {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(reason, "reason");
    }
}

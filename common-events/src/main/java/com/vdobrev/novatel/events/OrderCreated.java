package com.vdobrev.novatel.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record OrderCreated(
        UUID eventId,
        UUID orderId,
        Instant occurredAt,
        String customerId,
        String planCode,
        BigDecimal monthlyPrice,
        String phoneNumber
) implements OrderEvent {

    public OrderCreated {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(planCode, "planCode");
        Objects.requireNonNull(monthlyPrice, "monthlyPrice");
        Objects.requireNonNull(phoneNumber, "phoneNumber");
    }
}

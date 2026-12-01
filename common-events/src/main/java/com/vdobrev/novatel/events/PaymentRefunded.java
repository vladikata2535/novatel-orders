package com.vdobrev.novatel.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PaymentRefunded(
        UUID eventId,
        UUID orderId,
        Instant occurredAt,
        UUID paymentId,
        String customerId,
        BigDecimal amount
) implements PaymentEvent {

    public PaymentRefunded {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(paymentId, "paymentId");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(amount, "amount");
    }
}

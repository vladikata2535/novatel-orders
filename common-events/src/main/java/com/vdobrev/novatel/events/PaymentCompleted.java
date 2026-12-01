package com.vdobrev.novatel.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PaymentCompleted(
        UUID eventId,
        UUID orderId,
        Instant occurredAt,
        UUID paymentId,
        String customerId,
        String planCode,
        String phoneNumber,
        BigDecimal amount
) implements PaymentEvent {

    public PaymentCompleted {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(paymentId, "paymentId");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(planCode, "planCode");
        Objects.requireNonNull(phoneNumber, "phoneNumber");
        Objects.requireNonNull(amount, "amount");
    }
}

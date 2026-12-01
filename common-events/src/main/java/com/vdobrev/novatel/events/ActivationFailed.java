package com.vdobrev.novatel.events;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ActivationFailed(
        UUID eventId,
        UUID orderId,
        Instant occurredAt,
        String phoneNumber,
        String reason
) implements ProvisioningEvent {

    public ActivationFailed {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(phoneNumber, "phoneNumber");
        Objects.requireNonNull(reason, "reason");
    }
}

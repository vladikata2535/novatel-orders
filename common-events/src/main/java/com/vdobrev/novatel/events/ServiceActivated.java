package com.vdobrev.novatel.events;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ServiceActivated(
        UUID eventId,
        UUID orderId,
        Instant occurredAt,
        String phoneNumber,
        String planCode,
        String iccid
) implements ProvisioningEvent {

    public ServiceActivated {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(phoneNumber, "phoneNumber");
        Objects.requireNonNull(planCode, "planCode");
        Objects.requireNonNull(iccid, "iccid");
    }
}

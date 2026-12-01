package com.vdobrev.novatel.events;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.time.Instant;
import java.util.UUID;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(OrderEvent.class),
        @JsonSubTypes.Type(PaymentEvent.class),
        @JsonSubTypes.Type(ProvisioningEvent.class)
})
public sealed interface NovatelEvent permits OrderEvent, PaymentEvent, ProvisioningEvent {

    UUID eventId();

    UUID orderId();

    Instant occurredAt();

    String source();

    default String type() {
        return getClass().getSimpleName();
    }
}

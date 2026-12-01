package com.vdobrev.novatel.order.api;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

record EventView(
        UUID eventId,
        UUID orderId,
        String eventType,
        String sourceService,
        Instant occurredAt,
        Map<String, String> details
) {
}

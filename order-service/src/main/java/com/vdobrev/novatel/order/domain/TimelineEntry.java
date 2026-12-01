package com.vdobrev.novatel.order.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "order_event")
public class TimelineEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private UUID eventId;

    private UUID orderId;

    private String eventType;

    private String sourceService;

    private Instant occurredAt;

    private String payload;

    protected TimelineEntry() {
    }

    TimelineEntry(UUID eventId, UUID orderId, String eventType, String sourceService, Instant occurredAt,
                  String payload) {
        this.eventId = eventId;
        this.orderId = orderId;
        this.eventType = eventType;
        this.sourceService = sourceService;
        this.occurredAt = occurredAt;
        this.payload = payload;
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getSourceService() {
        return sourceService;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getPayload() {
        return payload;
    }
}

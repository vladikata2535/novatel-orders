package com.vdobrev.novatel.notification.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

@Entity
public class Notification {

    @Id
    private UUID id;

    private UUID eventId;

    private UUID orderId;

    @Enumerated(EnumType.STRING)
    private Channel channel;

    private String recipient;

    private String message;

    private Instant sentAt;

    protected Notification() {
    }

    Notification(UUID eventId, UUID orderId, Channel channel, String recipient, String message, Instant sentAt) {
        this.id = UUID.randomUUID();
        this.eventId = eventId;
        this.orderId = orderId;
        this.channel = channel;
        this.recipient = recipient;
        this.message = message;
        this.sentAt = sentAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public Channel getChannel() {
        return channel;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getMessage() {
        return message;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}

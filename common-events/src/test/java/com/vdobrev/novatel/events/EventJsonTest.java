package com.vdobrev.novatel.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EventJsonTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:15:30Z");

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Test
    void everyEventSurvivesARoundTripThroughTheRootType() throws JsonProcessingException {
        var orderId = UUID.randomUUID();
        List<NovatelEvent> events = List.of(
                new OrderCreated(UUID.randomUUID(), orderId, NOW, "NT-100201", "NOVA-M", new BigDecimal("29.99"), "0888123456"),
                new RefundRequested(UUID.randomUUID(), orderId, NOW, "ACTIVATION_FAILED"),
                new OrderStatusChanged(UUID.randomUUID(), orderId, NOW, "PENDING", "PAID"),
                new PaymentCompleted(UUID.randomUUID(), orderId, NOW, UUID.randomUUID(), "NT-100201", "NOVA-M", "0888123456", new BigDecimal("29.99")),
                new PaymentFailed(UUID.randomUUID(), orderId, NOW, "NT-100209", "CREDIT_CHECK_FAILED"),
                new PaymentRefunded(UUID.randomUUID(), orderId, NOW, UUID.randomUUID(), "NT-100201", new BigDecimal("29.99")),
                new ServiceActivated(UUID.randomUUID(), orderId, NOW, "0888123456", "NOVA-M", "8935901000000000003"),
                new ActivationFailed(UUID.randomUUID(), orderId, NOW, "0888123456", "NETWORK_TIMEOUT"));

        for (var event : events) {
            var json = objectMapper.writeValueAsString(event);

            assertThat(json).contains("\"type\":\"" + event.type() + "\"").doesNotContain("source");
            assertThat(objectMapper.readValue(json, NovatelEvent.class)).isEqualTo(event);
        }
    }

    @Test
    void eachEventFamilyNamesTheServiceThatProducesIt() {
        var orderId = UUID.randomUUID();

        assertThat(new RefundRequested(UUID.randomUUID(), orderId, NOW, "X").source()).isEqualTo("order-service");
        assertThat(new PaymentFailed(UUID.randomUUID(), orderId, NOW, "NT-100209", "X").source()).isEqualTo("billing-service");
        assertThat(new ActivationFailed(UUID.randomUUID(), orderId, NOW, "0888123456", "X").source())
                .isEqualTo("provisioning-service");
    }

    @Test
    void topicTypeAcceptsOnlyItsOwnEvents() throws JsonProcessingException {
        var event = new PaymentFailed(UUID.randomUUID(), UUID.randomUUID(), NOW, "NT-100209", "CREDIT_CHECK_FAILED");
        var json = objectMapper.writeValueAsString(event);

        assertThat(objectMapper.readValue(json, PaymentEvent.class)).isEqualTo(event);
        assertThatThrownBy(() -> objectMapper.readValue(json, OrderEvent.class))
                .isInstanceOf(JsonProcessingException.class);
    }

    @Test
    void eventWithoutOrderIdIsRejected() {
        var json = """
                {"type":"RefundRequested","eventId":"%s","occurredAt":"2026-03-01T10:15:30Z","reason":"X"}
                """.formatted(UUID.randomUUID());

        assertThatThrownBy(() -> objectMapper.readValue(json, NovatelEvent.class))
                .isInstanceOf(JsonProcessingException.class)
                .hasMessageContaining("orderId");
    }

    @Test
    void derivedEventIdsAreStablePerSourceAndResultType() {
        var source = UUID.randomUUID();

        assertThat(EventIds.derivedFrom(source, PaymentCompleted.class))
                .isEqualTo(EventIds.derivedFrom(source, PaymentCompleted.class))
                .isNotEqualTo(EventIds.derivedFrom(source, PaymentFailed.class))
                .isNotEqualTo(EventIds.derivedFrom(UUID.randomUUID(), PaymentCompleted.class));
    }

    @Test
    void deadLetterTopicIsNamedPerConsumerGroup() {
        assertThat(Topics.deadLetter(Topics.PAYMENTS, "notification-service"))
                .isEqualTo("payments.events.notification-service.DLT");
    }
}

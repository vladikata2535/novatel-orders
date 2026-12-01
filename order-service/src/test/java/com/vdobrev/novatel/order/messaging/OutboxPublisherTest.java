package com.vdobrev.novatel.order.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vdobrev.novatel.events.EventHeaders;
import com.vdobrev.novatel.events.Topics;
import com.vdobrev.novatel.order.config.OutboxProperties;
import com.vdobrev.novatel.order.persistence.OutboxMessage;
import com.vdobrev.novatel.order.persistence.OutboxRepository;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.errors.TimeoutException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

class OutboxPublisherTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");

    private final OutboxRepository outbox = mock(OutboxRepository.class);
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
    private final OutboxPublisher publisher = new OutboxPublisher(
            outbox,
            kafkaTemplate,
            new OutboxProperties(Duration.ofMillis(500), 50, Duration.ofSeconds(1)),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void sendsPendingMessagesKeyedByOrderAndMarksThemPublished() {
        var first = message("corr-1");
        var second = message(null);
        when(outbox.lockUnpublished(50)).thenReturn(List.of(first, second));
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenReturn(sent());

        var published = publisher.publishPending();

        assertThat(published).isEqualTo(2);
        assertThat(first.getPublishedAt()).isEqualTo(NOW);
        assertThat(second.getPublishedAt()).isEqualTo(NOW);
        var records = sentRecords(2);
        assertThat(records.getFirst().topic()).isEqualTo(Topics.ORDERS);
        assertThat(records.getFirst().key()).isEqualTo(first.getAggregateId().toString());
        assertThat(records.getFirst().value()).isEqualTo(first.getPayload());
        assertThat(new String(records.getFirst().headers().lastHeader(EventHeaders.CORRELATION_ID).value(),
                StandardCharsets.UTF_8)).isEqualTo("corr-1");
        assertThat(records.get(1).headers().lastHeader(EventHeaders.CORRELATION_ID)).isNull();
    }

    @Test
    void stopsAtTheFirstFailedSendSoLaterMessagesKeepTheirOrder() {
        var first = message("corr-1");
        var second = message("corr-2");
        var third = message("corr-3");
        when(outbox.lockUnpublished(50)).thenReturn(List.of(first, second, third));
        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenReturn(sent())
                .thenReturn(CompletableFuture.failedFuture(new TimeoutException("broker unavailable")));

        var published = publisher.publishPending();

        assertThat(published).isEqualTo(1);
        assertThat(first.getPublishedAt()).isEqualTo(NOW);
        assertThat(second.getPublishedAt()).isNull();
        assertThat(third.getPublishedAt()).isNull();
        sentRecords(2);
    }

    @Test
    void doesNothingWhenTheOutboxIsEmpty() {
        when(outbox.lockUnpublished(50)).thenReturn(List.of());

        assertThat(publisher.publishPending()).isZero();
    }

    private static OutboxMessage message(String correlationId) {
        var orderId = UUID.randomUUID();
        return new OutboxMessage(UUID.randomUUID(), orderId, Topics.ORDERS, "OrderCreated",
                "{\"orderId\":\"" + orderId + "\"}", correlationId, NOW.minusSeconds(1));
    }

    private static CompletableFuture<SendResult<String, String>> sent() {
        return CompletableFuture.completedFuture(null);
    }

    @SuppressWarnings("unchecked")
    private List<ProducerRecord<String, String>> sentRecords(int expected) {
        var captor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate, times(expected)).send(captor.capture());
        return captor.getAllValues().stream().map(record -> (ProducerRecord<String, String>) record).toList();
    }
}

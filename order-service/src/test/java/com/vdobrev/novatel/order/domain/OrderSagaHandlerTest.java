package com.vdobrev.novatel.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.vdobrev.novatel.events.ActivationFailed;
import com.vdobrev.novatel.events.EventIds;
import com.vdobrev.novatel.events.OrderEvent;
import com.vdobrev.novatel.events.OrderStatusChanged;
import com.vdobrev.novatel.events.PaymentCompleted;
import com.vdobrev.novatel.events.RefundRequested;
import com.vdobrev.novatel.events.ServiceActivated;
import com.vdobrev.novatel.order.messaging.OutboxWriter;
import com.vdobrev.novatel.order.persistence.OrderRepository;
import com.vdobrev.novatel.order.persistence.ProcessedEventRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OrderSagaHandlerTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:05Z");
    private static final Plan NOVA_M = new Plan("NOVA-M", "Nova M", new BigDecimal("29.99"), 40, "40 GB");

    private final OrderRepository orders = mock(OrderRepository.class);
    private final ProcessedEventRepository processedEvents = mock(ProcessedEventRepository.class);
    private final OrderTimeline timeline = mock(OrderTimeline.class);
    private final OutboxWriter outboxWriter = mock(OutboxWriter.class);
    private final OrderSagaHandler handler = new OrderSagaHandler(
            orders, processedEvents, timeline, outboxWriter, Clock.fixed(NOW, ZoneOffset.UTC));

    private final Order order = Order.place("NT-100201", NOVA_M, "0888123456", NOW.minusSeconds(5));

    @Test
    void paymentCompletedMarksThePendingOrderAsPaid() {
        var event = paymentCompleted();
        givenNewEvent(event.eventId());

        handler.handle(event);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        verify(timeline).record(event);
        verify(outboxWriter).append(new OrderStatusChanged(
                EventIds.derivedFrom(event.eventId(), OrderStatusChanged.class), order.getId(), NOW, "PENDING", "PAID"));
    }

    @Test
    void duplicateEventIsSkippedWithoutTouchingTheOrder() {
        var event = paymentCompleted();
        when(processedEvents.insertIfAbsent(event.eventId(), NOW)).thenReturn(0);

        handler.handle(event);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        verify(orders, never()).findById(any());
        verifyNoInteractions(timeline, outboxWriter);
    }

    @Test
    void activationFailureAfterPaymentRequestsARefundAndAnnouncesTheNewStatus() {
        order.moveTo(OrderStatus.PAID, NOW.minusSeconds(3));
        var event = new ActivationFailed(UUID.randomUUID(), order.getId(), NOW, "0888123456", "NETWORK_TIMEOUT");
        givenNewEvent(event.eventId());

        handler.handle(event);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.FAILED);
        var published = ArgumentCaptor.forClass(OrderEvent.class);
        verify(outboxWriter, times(2)).append(published.capture());
        var refund = new RefundRequested(
                EventIds.derivedFrom(event.eventId(), RefundRequested.class), order.getId(), NOW, "NETWORK_TIMEOUT");
        assertThat(published.getAllValues()).containsExactly(refund, new OrderStatusChanged(
                EventIds.derivedFrom(event.eventId(), OrderStatusChanged.class), order.getId(), NOW, "PAID", "FAILED"));
        verify(timeline).record(refund);
    }

    @Test
    void eventThatDoesNotFitTheCurrentStatusIsRecordedButIgnored() {
        var event = new ServiceActivated(UUID.randomUUID(), order.getId(), NOW, "0888123456", "NOVA-M", "8935901");
        givenNewEvent(event.eventId());

        handler.handle(event);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        verify(timeline).record(event);
        verifyNoInteractions(outboxWriter);
    }

    @Test
    void eventForAnUnknownOrderIsInvalid() {
        var event = paymentCompleted();
        when(processedEvents.insertIfAbsent(event.eventId(), NOW)).thenReturn(1);
        when(orders.findById(order.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> handler.handle(event)).isInstanceOf(InvalidEventException.class);
    }

    @Test
    void ownOrderEventsAreRejectedBeforeTheyAreMarkedAsProcessed() {
        var event = new RefundRequested(UUID.randomUUID(), order.getId(), NOW, "ACTIVATION_FAILED");

        assertThatThrownBy(() -> handler.handle(event)).isInstanceOf(InvalidEventException.class);
        verifyNoInteractions(processedEvents);
    }

    private PaymentCompleted paymentCompleted() {
        return new PaymentCompleted(UUID.randomUUID(), order.getId(), NOW, UUID.randomUUID(), "NT-100201",
                "NOVA-M", "0888123456", new BigDecimal("29.99"));
    }

    private void givenNewEvent(UUID eventId) {
        when(processedEvents.insertIfAbsent(eventId, NOW)).thenReturn(1);
        when(orders.findById(order.getId())).thenReturn(Optional.of(order));
    }
}

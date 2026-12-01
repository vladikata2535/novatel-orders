package com.vdobrev.novatel.billing.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.vdobrev.novatel.billing.config.BillingProperties;
import com.vdobrev.novatel.billing.messaging.PaymentEventPublisher;
import com.vdobrev.novatel.billing.persistence.PaymentRepository;
import com.vdobrev.novatel.billing.persistence.ProcessedEventRepository;
import com.vdobrev.novatel.events.EventIds;
import com.vdobrev.novatel.events.OrderCreated;
import com.vdobrev.novatel.events.OrderStatusChanged;
import com.vdobrev.novatel.events.PaymentCompleted;
import com.vdobrev.novatel.events.PaymentEvent;
import com.vdobrev.novatel.events.PaymentFailed;
import com.vdobrev.novatel.events.PaymentRefunded;
import com.vdobrev.novatel.events.RefundRequested;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class BillingServiceTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:01Z");

    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final ProcessedEventRepository processedEvents = mock(ProcessedEventRepository.class);
    private final PaymentEventPublisher publisher = mock(PaymentEventPublisher.class);
    private final BillingService billingService = new BillingService(
            payments,
            processedEvents,
            new CreditCheck(new BillingProperties(new BigDecimal("40.00"), Duration.ofSeconds(10))),
            publisher,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void savedPaymentsAreReturnedAsIs() {
        when(payments.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void approvedOrderPublishesPaymentCompletedWithADerivedEventId() {
        var order = orderCreated("NT-100201", "29.99");
        when(processedEvents.insertIfAbsent(order.eventId(), NOW)).thenReturn(1);

        billingService.handle(order);

        var published = (PaymentCompleted) publishedEvent();
        assertThat(published.eventId()).isEqualTo(EventIds.derivedFrom(order.eventId(), PaymentCompleted.class));
        assertThat(published.amount()).isEqualByComparingTo("29.99");
        assertThat(published.phoneNumber()).isEqualTo("0888123456");
    }

    @Test
    void rejectedOrderPublishesPaymentFailed() {
        var order = orderCreated("NT-100209", "59.99");
        when(processedEvents.insertIfAbsent(order.eventId(), NOW)).thenReturn(1);

        billingService.handle(order);

        assertThat(publishedEvent()).isEqualTo(new PaymentFailed(
                EventIds.derivedFrom(order.eventId(), PaymentFailed.class), order.orderId(), NOW, "NT-100209",
                "CREDIT_CHECK_FAILED"));
    }

    @Test
    void duplicateOrderIsNotChargedTwice() {
        var order = orderCreated("NT-100201", "29.99");
        when(processedEvents.insertIfAbsent(order.eventId(), NOW)).thenReturn(0);

        billingService.handle(order);

        verifyNoInteractions(payments, publisher);
    }

    @Test
    void refundReversesACompletedPayment() {
        var payment = Payment.completed(orderCreated("NT-100201", "29.99"), NOW.minusSeconds(5));
        var request = new RefundRequested(UUID.randomUUID(), payment.getOrderId(), NOW, "ACTIVATION_FAILED");
        when(processedEvents.insertIfAbsent(request.eventId(), NOW)).thenReturn(1);
        when(payments.findByOrderId(payment.getOrderId())).thenReturn(Optional.of(payment));

        billingService.handle(request);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(publishedEvent()).isEqualTo(new PaymentRefunded(
                EventIds.derivedFrom(request.eventId(), PaymentRefunded.class), payment.getOrderId(), NOW,
                payment.getId(), "NT-100201", new BigDecimal("29.99")));
    }

    @Test
    void refundOfAFailedPaymentIsIgnored() {
        var payment = Payment.failed(orderCreated("NT-100209", "59.99"), "CREDIT_CHECK_FAILED", NOW);
        var request = new RefundRequested(UUID.randomUUID(), payment.getOrderId(), NOW, "ACTIVATION_FAILED");
        when(processedEvents.insertIfAbsent(request.eventId(), NOW)).thenReturn(1);
        when(payments.findByOrderId(payment.getOrderId())).thenReturn(Optional.of(payment));

        billingService.handle(request);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        verifyNoInteractions(publisher);
    }

    @Test
    void refundWithoutAPaymentIsInvalid() {
        var request = new RefundRequested(UUID.randomUUID(), UUID.randomUUID(), NOW, "ACTIVATION_FAILED");
        when(processedEvents.insertIfAbsent(request.eventId(), NOW)).thenReturn(1);
        when(payments.findByOrderId(request.orderId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> billingService.handle(request)).isInstanceOf(InvalidEventException.class);
    }

    @Test
    void statusChangesAreNotBillingEvents() {
        billingService.handle(new OrderStatusChanged(UUID.randomUUID(), UUID.randomUUID(), NOW, "PENDING", "PAID"));

        verifyNoInteractions(processedEvents, payments, publisher);
    }

    private static OrderCreated orderCreated(String customerId, String price) {
        return new OrderCreated(UUID.randomUUID(), UUID.randomUUID(), NOW.minusSeconds(1), customerId, "NOVA-M",
                new BigDecimal(price), "0888123456");
    }

    private PaymentEvent publishedEvent() {
        var captor = ArgumentCaptor.forClass(PaymentEvent.class);
        verify(publisher).publish(captor.capture());
        return captor.getValue();
    }
}

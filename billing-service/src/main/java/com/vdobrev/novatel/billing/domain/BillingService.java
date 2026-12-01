package com.vdobrev.novatel.billing.domain;

import com.vdobrev.novatel.billing.messaging.PaymentEventPublisher;
import com.vdobrev.novatel.billing.persistence.PaymentRepository;
import com.vdobrev.novatel.billing.persistence.ProcessedEventRepository;
import com.vdobrev.novatel.events.EventIds;
import com.vdobrev.novatel.events.OrderCreated;
import com.vdobrev.novatel.events.OrderEvent;
import com.vdobrev.novatel.events.OrderStatusChanged;
import com.vdobrev.novatel.events.PaymentCompleted;
import com.vdobrev.novatel.events.PaymentFailed;
import com.vdobrev.novatel.events.PaymentRefunded;
import com.vdobrev.novatel.events.RefundRequested;
import java.time.Clock;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillingService {

    private static final Logger log = LoggerFactory.getLogger(BillingService.class);

    private final PaymentRepository payments;
    private final ProcessedEventRepository processedEvents;
    private final CreditCheck creditCheck;
    private final PaymentEventPublisher publisher;
    private final Clock clock;

    BillingService(PaymentRepository payments, ProcessedEventRepository processedEvents, CreditCheck creditCheck,
                   PaymentEventPublisher publisher, Clock clock) {
        this.payments = payments;
        this.processedEvents = processedEvents;
        this.creditCheck = creditCheck;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Transactional
    public void handle(OrderEvent event) {
        switch (event) {
            case OrderCreated created -> processOnce(created, this::charge);
            case RefundRequested requested -> processOnce(requested, this::refund);
            case OrderStatusChanged changed -> log.debug("Ignoring status change of order {}", changed.orderId());
        }
    }

    private <T extends OrderEvent> void processOnce(T event, Consumer<T> action) {
        if (processedEvents.insertIfAbsent(event.eventId(), clock.instant()) == 0) {
            log.info("Skipping duplicate {} {}", event.type(), event.eventId());
            return;
        }
        action.accept(event);
    }

    private void charge(OrderCreated order) {
        var now = clock.instant();
        var rejection = creditCheck.rejectionReason(order.customerId(), order.monthlyPrice());
        if (rejection.isPresent()) {
            payments.save(Payment.failed(order, rejection.get(), now));
            log.info("Payment for order {} rejected: {}", order.orderId(), rejection.get());
            publisher.publish(new PaymentFailed(
                    EventIds.derivedFrom(order.eventId(), PaymentFailed.class),
                    order.orderId(),
                    now,
                    order.customerId(),
                    rejection.get()));
            return;
        }
        var payment = payments.save(Payment.completed(order, now));
        log.info("Charged {} for order {}", payment.getAmount(), order.orderId());
        publisher.publish(new PaymentCompleted(
                EventIds.derivedFrom(order.eventId(), PaymentCompleted.class),
                order.orderId(),
                now,
                payment.getId(),
                payment.getCustomerId(),
                payment.getPlanCode(),
                payment.getPhoneNumber(),
                payment.getAmount()));
    }

    private void refund(RefundRequested request) {
        var payment = payments.findByOrderId(request.orderId())
                .orElseThrow(() -> new InvalidEventException("No payment for order " + request.orderId()));
        var now = clock.instant();
        if (!payment.refund(now)) {
            log.warn("Payment {} for order {} is {} and cannot be refunded", payment.getId(), request.orderId(),
                    payment.getStatus());
            return;
        }
        log.info("Refunded {} for order {} after {}", payment.getAmount(), request.orderId(), request.reason());
        publisher.publish(new PaymentRefunded(
                EventIds.derivedFrom(request.eventId(), PaymentRefunded.class),
                request.orderId(),
                now,
                payment.getId(),
                payment.getCustomerId(),
                payment.getAmount()));
    }
}

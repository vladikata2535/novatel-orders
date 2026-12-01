package com.vdobrev.novatel.order.domain;

import com.vdobrev.novatel.events.ActivationFailed;
import com.vdobrev.novatel.events.EventIds;
import com.vdobrev.novatel.events.NovatelEvent;
import com.vdobrev.novatel.events.OrderEvent;
import com.vdobrev.novatel.events.OrderStatusChanged;
import com.vdobrev.novatel.events.PaymentCompleted;
import com.vdobrev.novatel.events.PaymentFailed;
import com.vdobrev.novatel.events.PaymentRefunded;
import com.vdobrev.novatel.events.RefundRequested;
import com.vdobrev.novatel.events.ServiceActivated;
import com.vdobrev.novatel.order.messaging.OutboxWriter;
import com.vdobrev.novatel.order.persistence.OrderRepository;
import com.vdobrev.novatel.order.persistence.ProcessedEventRepository;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderSagaHandler {

    private static final Logger log = LoggerFactory.getLogger(OrderSagaHandler.class);

    private final OrderRepository orders;
    private final ProcessedEventRepository processedEvents;
    private final OrderTimeline timeline;
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    OrderSagaHandler(OrderRepository orders, ProcessedEventRepository processedEvents, OrderTimeline timeline,
                     OutboxWriter outboxWriter, Clock clock) {
        this.orders = orders;
        this.processedEvents = processedEvents;
        this.timeline = timeline;
        this.outboxWriter = outboxWriter;
        this.clock = clock;
    }

    @Transactional
    public void handle(NovatelEvent event) {
        var target = targetStatus(event);
        if (processedEvents.insertIfAbsent(event.eventId(), clock.instant()) == 0) {
            log.info("Skipping duplicate {} {}", event.type(), event.eventId());
            return;
        }
        var order = orders.findById(event.orderId())
                .orElseThrow(() -> new InvalidEventException("Order " + event.orderId() + " does not exist"));
        timeline.record(event);
        var previous = order.getStatus();
        var now = clock.instant();
        if (!order.moveTo(target, now)) {
            log.warn("Ignoring {} for order {}: {} cannot move to {}", event.type(), order.getId(), previous, target);
            return;
        }
        log.info("Order {} moved from {} to {} after {}", order.getId(), previous, target, event.type());
        if (event instanceof ActivationFailed failed) {
            var refund = new RefundRequested(
                    EventIds.derivedFrom(event.eventId(), RefundRequested.class), order.getId(), now, failed.reason());
            timeline.record(refund);
            outboxWriter.append(refund);
        }
        outboxWriter.append(new OrderStatusChanged(
                EventIds.derivedFrom(event.eventId(), OrderStatusChanged.class),
                order.getId(),
                now,
                previous.name(),
                target.name()));
    }

    private static OrderStatus targetStatus(NovatelEvent event) {
        return switch (event) {
            case PaymentCompleted completed -> OrderStatus.PAID;
            case PaymentFailed failed -> OrderStatus.REJECTED;
            case PaymentRefunded refunded -> OrderStatus.REFUNDED;
            case ServiceActivated activated -> OrderStatus.ACTIVE;
            case ActivationFailed failed -> OrderStatus.FAILED;
            case OrderEvent own -> throw new InvalidEventException(own.type() + " is not part of the order saga input");
        };
    }
}

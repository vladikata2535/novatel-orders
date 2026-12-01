package com.vdobrev.novatel.provisioning.domain;

import com.vdobrev.novatel.events.ActivationFailed;
import com.vdobrev.novatel.events.EventIds;
import com.vdobrev.novatel.events.PaymentCompleted;
import com.vdobrev.novatel.events.PaymentEvent;
import com.vdobrev.novatel.events.ProvisioningEvent;
import com.vdobrev.novatel.events.ServiceActivated;
import com.vdobrev.novatel.provisioning.messaging.ProvisioningEventPublisher;
import com.vdobrev.novatel.provisioning.persistence.ActivationRepository;
import com.vdobrev.novatel.provisioning.persistence.ProcessedEventRepository;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ProvisioningService {

    private static final Logger log = LoggerFactory.getLogger(ProvisioningService.class);

    private final ActivationRepository activations;
    private final ProcessedEventRepository processedEvents;
    private final NetworkSimulator network;
    private final ProvisioningEventPublisher publisher;
    private final TransactionTemplate transaction;
    private final Clock clock;

    ProvisioningService(ActivationRepository activations, ProcessedEventRepository processedEvents,
                        NetworkSimulator network, ProvisioningEventPublisher publisher,
                        TransactionTemplate transaction, Clock clock) {
        this.activations = activations;
        this.processedEvents = processedEvents;
        this.network = network;
        this.publisher = publisher;
        this.transaction = transaction;
        this.clock = clock;
    }

    public void handle(PaymentEvent event) {
        if (!(event instanceof PaymentCompleted payment)) {
            return;
        }
        if (processedEvents.existsById(payment.eventId()) || activations.existsByOrderId(payment.orderId())) {
            log.info("Order {} is already provisioned, skipping {}", payment.orderId(), payment.eventId());
            return;
        }
        var outcome = network.activate(payment.phoneNumber());
        transaction.executeWithoutResult(status -> record(payment, outcome));
    }

    private void record(PaymentCompleted payment, ActivationOutcome outcome) {
        var now = clock.instant();
        if (processedEvents.insertIfAbsent(payment.eventId(), now) == 0) {
            return;
        }
        activations.save(Activation.of(payment, outcome, now));
        publisher.publish(resultEvent(payment, outcome, now));
    }

    private static ProvisioningEvent resultEvent(PaymentCompleted payment, ActivationOutcome outcome,
                                                 Instant now) {
        return switch (outcome) {
            case ActivationOutcome.Activated activated -> {
                log.info("Activated {} on {} for order {}", payment.planCode(), payment.phoneNumber(), payment.orderId());
                yield new ServiceActivated(
                        EventIds.derivedFrom(payment.eventId(), ServiceActivated.class),
                        payment.orderId(),
                        now,
                        payment.phoneNumber(),
                        payment.planCode(),
                        activated.iccid());
            }
            case ActivationOutcome.Rejected rejected -> {
                log.warn("Activation for order {} failed: {}", payment.orderId(), rejected.reason());
                yield new ActivationFailed(
                        EventIds.derivedFrom(payment.eventId(), ActivationFailed.class),
                        payment.orderId(),
                        now,
                        payment.phoneNumber(),
                        rejected.reason());
            }
        };
    }
}

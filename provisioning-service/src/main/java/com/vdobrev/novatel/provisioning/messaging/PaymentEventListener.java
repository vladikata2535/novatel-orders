package com.vdobrev.novatel.provisioning.messaging;

import com.vdobrev.novatel.events.PaymentEvent;
import com.vdobrev.novatel.events.Topics;
import com.vdobrev.novatel.provisioning.domain.ProvisioningService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
class PaymentEventListener {

    private final ProvisioningService provisioningService;

    PaymentEventListener(ProvisioningService provisioningService) {
        this.provisioningService = provisioningService;
    }

    @KafkaListener(topics = Topics.PAYMENTS)
    void onPaymentEvent(PaymentEvent event, Acknowledgment acknowledgment) {
        provisioningService.handle(event);
        acknowledgment.acknowledge();
    }
}

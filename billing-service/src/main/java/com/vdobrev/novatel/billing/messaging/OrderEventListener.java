package com.vdobrev.novatel.billing.messaging;

import com.vdobrev.novatel.billing.domain.BillingService;
import com.vdobrev.novatel.events.OrderEvent;
import com.vdobrev.novatel.events.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
class OrderEventListener {

    private final BillingService billingService;

    OrderEventListener(BillingService billingService) {
        this.billingService = billingService;
    }

    @KafkaListener(topics = Topics.ORDERS)
    void onOrderEvent(OrderEvent event, Acknowledgment acknowledgment) {
        billingService.handle(event);
        acknowledgment.acknowledge();
    }
}

package com.vdobrev.novatel.order.messaging;

import com.vdobrev.novatel.events.NovatelEvent;
import com.vdobrev.novatel.events.Topics;
import com.vdobrev.novatel.order.domain.OrderSagaHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
class SagaEventListener {

    private final OrderSagaHandler sagaHandler;

    SagaEventListener(OrderSagaHandler sagaHandler) {
        this.sagaHandler = sagaHandler;
    }

    @KafkaListener(topics = {Topics.PAYMENTS, Topics.PROVISIONING})
    void onEvent(NovatelEvent event, Acknowledgment acknowledgment) {
        sagaHandler.handle(event);
        acknowledgment.acknowledge();
    }
}

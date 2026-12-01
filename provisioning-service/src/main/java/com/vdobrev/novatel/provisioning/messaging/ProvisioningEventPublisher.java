package com.vdobrev.novatel.provisioning.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vdobrev.novatel.events.EventHeaders;
import com.vdobrev.novatel.events.ProvisioningEvent;
import com.vdobrev.novatel.events.Topics;
import com.vdobrev.novatel.provisioning.config.ProvisioningProperties;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ProvisioningEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final ProvisioningProperties properties;

    ProvisioningEventPublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
                          ProvisioningProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public void publish(ProvisioningEvent event) {
        var record = new ProducerRecord<>(Topics.PROVISIONING, event.orderId().toString(), toJson(event));
        var correlationId = CorrelationContext.current();
        if (correlationId != null) {
            record.headers().add(EventHeaders.CORRELATION_ID, correlationId.getBytes(StandardCharsets.UTF_8));
        }
        try {
            kafkaTemplate.send(record).get(properties.publishTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing " + event.type(), e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Could not publish " + event.type(), e);
        }
    }

    private String toJson(ProvisioningEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize " + event.type(), e);
        }
    }
}

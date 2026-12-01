package com.vdobrev.novatel.order.messaging;

import com.vdobrev.novatel.events.EventHeaders;
import com.vdobrev.novatel.order.config.OutboxProperties;
import com.vdobrev.novatel.order.persistence.OutboxMessage;
import com.vdobrev.novatel.order.persistence.OutboxRepository;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxProperties properties;
    private final Clock clock;

    OutboxPublisher(OutboxRepository outbox, KafkaTemplate<String, String> kafkaTemplate,
                    OutboxProperties properties, Clock clock) {
        this.outbox = outbox;
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public int publishPending() {
        var published = 0;
        for (var message : outbox.lockUnpublished(properties.batchSize())) {
            if (!send(message)) {
                break;
            }
            message.markPublished(clock.instant());
            published++;
        }
        return published;
    }

    private boolean send(OutboxMessage message) {
        var record = new ProducerRecord<>(message.getTopic(), message.getAggregateId().toString(), message.getPayload());
        if (message.getCorrelationId() != null) {
            record.headers().add(EventHeaders.CORRELATION_ID, message.getCorrelationId().getBytes(StandardCharsets.UTF_8));
        }
        try {
            kafkaTemplate.send(record).get(properties.sendTimeout().toMillis(), TimeUnit.MILLISECONDS);
            log.debug("Published {} {} for order {}", message.getEventType(), message.getEventId(), message.getAggregateId());
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            log.warn("Outbox event {} stays pending: {}", message.getEventId(), e.getMessage());
            return false;
        }
    }
}

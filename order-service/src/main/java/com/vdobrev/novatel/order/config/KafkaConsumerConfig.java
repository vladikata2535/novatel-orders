package com.vdobrev.novatel.order.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vdobrev.novatel.events.Topics;
import com.vdobrev.novatel.order.domain.InvalidEventException;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.support.converter.StringJsonMessageConverter;
import org.springframework.util.backoff.FixedBackOff;

@Configuration(proxyBeanMethods = false)
class KafkaConsumerConfig {

    private static final int MAX_RETRIES = 3;

    @Bean
    RecordMessageConverter recordMessageConverter(ObjectMapper objectMapper) {
        return new StringJsonMessageConverter(objectMapper);
    }

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate, KafkaProperties properties) {
        var consumerGroup = properties.getConsumer().getGroupId();
        var recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate, (record, exception) ->
                new TopicPartition(Topics.deadLetter(record.topic(), consumerGroup), record.partition()));
        var backOff = new ExponentialBackOffWithMaxRetries(MAX_RETRIES);
        backOff.setInitialInterval(500);
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(5_000);
        var errorHandler = new DefaultErrorHandler(recoverer, backOff);
        errorHandler.addNotRetryableExceptions(InvalidEventException.class);
        return errorHandler;
    }

    @Bean
    ConcurrentKafkaListenerContainerFactory<String, String> liveEventsContainerFactory(
            ConsumerFactory<String, String> consumerFactory, RecordMessageConverter recordMessageConverter) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, String>();
        factory.setConsumerFactory(consumerFactory);
        factory.setRecordMessageConverter(recordMessageConverter);
        factory.setCommonErrorHandler(new DefaultErrorHandler(new FixedBackOff(0, 0)));
        return factory;
    }

    @Bean
    KafkaAdmin.NewTopics deadLetterTopics(KafkaProperties properties) {
        var consumerGroup = properties.getConsumer().getGroupId();
        return new KafkaAdmin.NewTopics(
                TopicBuilder.name(Topics.deadLetter(Topics.PAYMENTS, consumerGroup)).partitions(Topics.PARTITIONS).build(),
                TopicBuilder.name(Topics.deadLetter(Topics.PROVISIONING, consumerGroup)).partitions(Topics.PARTITIONS).build());
    }
}

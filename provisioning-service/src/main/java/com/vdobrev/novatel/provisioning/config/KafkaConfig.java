package com.vdobrev.novatel.provisioning.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vdobrev.novatel.provisioning.domain.InvalidEventException;
import com.vdobrev.novatel.events.Topics;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.support.converter.StringJsonMessageConverter;

@Configuration(proxyBeanMethods = false)
class KafkaConfig {

    private static final int MAX_RETRIES = 3;

    @Bean
    KafkaAdmin.NewTopics provisioningTopics(KafkaProperties properties) {
        var consumerGroup = properties.getConsumer().getGroupId();
        return new KafkaAdmin.NewTopics(
                TopicBuilder.name(Topics.PROVISIONING).partitions(Topics.PARTITIONS).build(),
                TopicBuilder.name(Topics.deadLetter(Topics.PAYMENTS, consumerGroup)).partitions(Topics.PARTITIONS).build());
    }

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
}

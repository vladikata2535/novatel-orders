package com.vdobrev.novatel.provisioning;

import static org.awaitility.Awaitility.await;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vdobrev.novatel.events.EventHeaders;
import com.vdobrev.novatel.events.NovatelEvent;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.function.Predicate;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

@SpringBootTest(properties = {
        "provisioning.min-activation-delay=0ms",
        "provisioning.max-activation-delay=0ms",
        "provisioning.failure-rate=0"
})
@Testcontainers(disabledWithoutDocker = true)
abstract class IntegrationTest {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:3.9.1");

    static {
        POSTGRES.start();
        KAFKA.start();
    }

    @DynamicPropertySource
    static void infrastructure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ConsumerFactory<String, String> consumerFactory;

    private final List<Consumer<String, String>> readers = new ArrayList<>();

    @AfterEach
    void closeReaders() {
        readers.forEach(Consumer::close);
        readers.clear();
    }

    protected void send(String topic, NovatelEvent event) throws JsonProcessingException {
        send(topic, event, UUID.randomUUID().toString());
    }

    protected void send(String topic, NovatelEvent event, String correlationId) throws JsonProcessingException {
        var record = new ProducerRecord<>(topic, event.orderId().toString(), objectMapper.writeValueAsString(event));
        record.headers().add(EventHeaders.CORRELATION_ID, correlationId.getBytes(StandardCharsets.UTF_8));
        deliver(record);
    }

    protected void sendRaw(String topic, String key, String value) {
        deliver(new ProducerRecord<>(topic, key, value));
    }

    protected ConsumerRecord<String, String> awaitRecord(String topic, Predicate<ConsumerRecord<String, String>> match) {
        return awaitRecords(topic, match, records -> !records.isEmpty()).getFirst();
    }

    protected List<ConsumerRecord<String, String>> awaitRecords(String topic,
                                                                Predicate<ConsumerRecord<String, String>> match,
                                                                Predicate<List<ConsumerRecord<String, String>>> complete) {
        var reader = consumerFactory.createConsumer("it-" + UUID.randomUUID(), null);
        readers.add(reader);
        reader.subscribe(List.of(topic));
        var matched = new ArrayList<ConsumerRecord<String, String>>();
        await().atMost(Duration.ofSeconds(30)).until(() -> {
            reader.poll(Duration.ofMillis(250)).forEach(record -> {
                if (match.test(record)) {
                    matched.add(record);
                }
            });
            return complete.test(matched);
        });
        return matched;
    }

    protected List<ConsumerRecord<String, String>> collectFor(String topic, Predicate<ConsumerRecord<String, String>> match,
                                                              Duration window) {
        var reader = consumerFactory.createConsumer("it-" + UUID.randomUUID(), null);
        readers.add(reader);
        reader.subscribe(List.of(topic));
        var matched = new ArrayList<ConsumerRecord<String, String>>();
        var deadline = System.nanoTime() + window.toNanos();
        while (System.nanoTime() < deadline) {
            reader.poll(Duration.ofMillis(250)).forEach(record -> {
                if (match.test(record)) {
                    matched.add(record);
                }
            });
        }
        return matched;
    }

    protected static String header(ConsumerRecord<String, String> record, String name) {
        var header = record.headers().lastHeader(name);
        return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
    }

    private void deliver(ProducerRecord<String, String> record) {
        try {
            kafkaTemplate.send(record).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException e) {
            throw new IllegalStateException(e);
        }
    }
}

package com.vdobrev.novatel.order;

import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.JsonPath;
import com.vdobrev.novatel.events.PaymentCompleted;
import com.vdobrev.novatel.events.ServiceActivated;
import com.vdobrev.novatel.events.Topics;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LiveStreamIT extends IntegrationTest {

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final Queue<Stream<String>> streams = new ConcurrentLinkedQueue<>();

    @LocalServerPort
    private int port;

    @Autowired
    private KafkaListenerEndpointRegistry listenerRegistry;

    @BeforeEach
    void waitUntilTheLiveListenerOwnsItsPartitions() {
        await().atMost(Duration.ofSeconds(30)).until(() -> listenerRegistry.getAllListenerContainers().stream()
                .filter(container -> container.getGroupId() != null
                        && container.getGroupId().startsWith("order-service-live-"))
                .allMatch(container -> container.getAssignedPartitions() != null
                        && !container.getAssignedPartitions().isEmpty()));
    }

    @AfterEach
    void closeStreams() {
        streams.forEach(Stream::close);
    }

    @Test
    void orderStreamPushesASnapshotWhenTheStatusChanges() throws Exception {
        var orderId = placeOrder();
        var lines = open("/api/v1/orders/" + orderId + "/stream");
        awaitData(lines, data -> "PENDING".equals(JsonPath.read(data, "$.status")));

        send(Topics.PAYMENTS, new PaymentCompleted(UUID.randomUUID(), orderId, Instant.now(), UUID.randomUUID(),
                "NT-100206", "NOVA-M", "0888123456", new BigDecimal("29.99")));

        awaitData(lines, data -> "PAID".equals(JsonPath.read(data, "$.status"))
                && JsonPath.<List<String>>read(data, "$.timeline[*].eventType").contains("PaymentCompleted"));
    }

    @Test
    void eventFeedShowsEventsFromEveryService() throws Exception {
        var orderId = placeOrder();
        var lines = open("/api/v1/events/stream");

        send(Topics.PROVISIONING, new ServiceActivated(UUID.randomUUID(), orderId, Instant.now(), "0888123456",
                "NOVA-M", "89359010000000000039"));

        awaitData(lines, data -> orderId.toString().equals(JsonPath.read(data, "$.orderId"))
                && "provisioning-service".equals(JsonPath.read(data, "$.sourceService")));
    }

    private UUID placeOrder() throws Exception {
        var request = HttpRequest.newBuilder(uri("/api/v1/orders"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"customerId":"NT-100206","planCode":"NOVA-M","phoneNumber":"0888123456"}
                        """))
                .build();
        var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return UUID.fromString(JsonPath.read(response.body(), "$.orderId"));
    }

    private Queue<String> open(String path) {
        var lines = new ConcurrentLinkedQueue<String>();
        var request = HttpRequest.newBuilder(uri(path)).header("Accept", "text/event-stream").GET().build();
        httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofLines()).thenAccept(response -> {
            streams.add(response.body());
            Thread.ofVirtual().start(() -> response.body().forEach(lines::add));
        });
        return lines;
    }

    private static void awaitData(Queue<String> lines, Predicate<String> match) {
        await().atMost(Duration.ofSeconds(30)).until(() -> lines.stream()
                .filter(line -> line.startsWith("data:"))
                .map(line -> line.substring("data:".length()))
                .anyMatch(match));
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }
}

package com.vdobrev.novatel.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayRoutingTest {

    record ForwardedRequest(String service, String uri, String correlationId) {
    }

    private static final BlockingQueue<ForwardedRequest> FORWARDED = new LinkedBlockingQueue<>();
    private static final HttpServer ORDER_SERVICE = downstream("order-service");
    private static final HttpServer NOTIFICATION_SERVICE = downstream("notification-service");

    @DynamicPropertySource
    static void downstreamServices(DynamicPropertyRegistry registry) {
        registry.add("ORDER_SERVICE_URL", () -> "http://127.0.0.1:" + ORDER_SERVICE.getAddress().getPort());
        registry.add("NOTIFICATION_SERVICE_URL", () -> "http://127.0.0.1:" + NOTIFICATION_SERVICE.getAddress().getPort());
    }

    @AfterAll
    static void stopDownstreamServices() {
        ORDER_SERVICE.stop(0);
        NOTIFICATION_SERVICE.stop(0);
    }

    @Autowired
    private WebTestClient webTestClient;

    @BeforeEach
    void forgetEarlierRequests() {
        FORWARDED.clear();
    }

    @Test
    void orderRequestsGetANewCorrelationIdOnTheWayToTheOrderService() throws InterruptedException {
        var response = webTestClient.get().uri("/api/v1/orders/42")
                .exchange()
                .expectStatus().isOk()
                .returnResult(String.class);

        var correlationId = response.getResponseHeaders().getFirst(CorrelationIdFilter.HEADER);
        var forwarded = FORWARDED.poll(5, TimeUnit.SECONDS);
        assertThat(correlationId).isNotBlank();
        assertThat(forwarded).isEqualTo(new ForwardedRequest("order-service", "/api/v1/orders/42", correlationId));
    }

    @Test
    void plansAndEventStreamsAreServedByTheOrderService() throws InterruptedException {
        webTestClient.get().uri("/api/v1/plans").exchange().expectStatus().isOk();
        webTestClient.get().uri("/api/v1/events/stream").exchange().expectStatus().isOk();

        assertThat(FORWARDED.poll(5, TimeUnit.SECONDS)).extracting(ForwardedRequest::service).isEqualTo("order-service");
        assertThat(FORWARDED.poll(5, TimeUnit.SECONDS)).extracting(ForwardedRequest::uri).isEqualTo("/api/v1/events/stream");
    }

    @Test
    void notificationRequestsKeepTheCallersCorrelationId() throws InterruptedException {
        webTestClient.get().uri("/api/v1/notifications?orderId=42")
                .header(CorrelationIdFilter.HEADER, "corr-from-browser")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(CorrelationIdFilter.HEADER, "corr-from-browser");

        assertThat(FORWARDED.poll(5, TimeUnit.SECONDS)).isEqualTo(new ForwardedRequest(
                "notification-service", "/api/v1/notifications?orderId=42", "corr-from-browser"));
    }

    @Test
    void unknownPathsAreNotRouted() {
        webTestClient.get().uri("/api/v1/payments").exchange().expectStatus().isNotFound();
    }

    private static HttpServer downstream(String service) {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> answer(service, exchange));
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void answer(String service, HttpExchange exchange) throws IOException {
        FORWARDED.add(new ForwardedRequest(service, exchange.getRequestURI().toString(),
                exchange.getRequestHeaders().getFirst(CorrelationIdFilter.HEADER)));
        var body = "{\"service\":\"%s\"}".formatted(service).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, body.length);
        try (var output = exchange.getResponseBody()) {
            output.write(body);
        }
    }
}

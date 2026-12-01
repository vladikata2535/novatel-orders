package com.vdobrev.novatel.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vdobrev.novatel.events.ActivationFailed;
import com.vdobrev.novatel.events.EventHeaders;
import com.vdobrev.novatel.events.EventIds;
import com.vdobrev.novatel.events.PaymentCompleted;
import com.vdobrev.novatel.events.PaymentFailed;
import com.vdobrev.novatel.events.PaymentRefunded;
import com.vdobrev.novatel.events.RefundRequested;
import com.vdobrev.novatel.events.ServiceActivated;
import com.vdobrev.novatel.events.Topics;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class OrderFlowIT extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void placedOrderIsPublishedAsOrderCreatedWithTheCorrelationId() throws Exception {
        var orderId = placeOrder("NT-100201", "NOVA-M", "corr-placed");

        var record = awaitRecord(Topics.ORDERS, candidate -> candidate.key().equals(orderId.toString()));

        assertThat(record.value()).contains("\"type\":\"OrderCreated\"", "\"planCode\":\"NOVA-M\"");
        assertThat(new String(record.headers().lastHeader(EventHeaders.CORRELATION_ID).value(), StandardCharsets.UTF_8))
                .isEqualTo("corr-placed");
        mockMvc.perform(get("/api/v1/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.timeline[0].eventType").value("OrderCreated"));
    }

    @Test
    void paymentAndActivationMakeTheOrderActive() throws Exception {
        var orderId = placeOrder("NT-100202", "NOVA-S", "corr-happy");

        send(Topics.PAYMENTS, paymentCompleted(orderId));
        send(Topics.PROVISIONING, new ServiceActivated(UUID.randomUUID(), orderId, Instant.now(), "0888123456",
                "NOVA-S", "8935901000000000003"));

        awaitStatus(orderId, "ACTIVE");
        var details = orderJson(orderId);
        assertThat(JsonPath.<List<String>>read(details, "$.statusHistory[*].status"))
                .containsExactly("PENDING", "PAID", "ACTIVE");
        assertThat(JsonPath.<List<String>>read(details, "$.timeline[*].eventType"))
                .containsExactly("OrderCreated", "PaymentCompleted", "ServiceActivated");
    }

    @Test
    void failedActivationRequestsARefundAndTheRefundClosesTheOrder() throws Exception {
        var orderId = placeOrder("NT-100203", "NOVA-M", "corr-refund");
        send(Topics.PAYMENTS, paymentCompleted(orderId));
        awaitStatus(orderId, "PAID");

        var activationFailed = new ActivationFailed(UUID.randomUUID(), orderId, Instant.now(), "0888123456",
                "NETWORK_TIMEOUT");
        send(Topics.PROVISIONING, activationFailed);

        awaitStatus(orderId, "FAILED");
        var refundEventId = EventIds.derivedFrom(activationFailed.eventId(), RefundRequested.class);
        var refund = awaitRecord(Topics.ORDERS, candidate -> candidate.value().contains(refundEventId.toString()));
        assertThat(refund.key()).isEqualTo(orderId.toString());
        assertThat(refund.value()).contains("\"type\":\"RefundRequested\"", "\"reason\":\"NETWORK_TIMEOUT\"");

        send(Topics.PAYMENTS, new PaymentRefunded(UUID.randomUUID(), orderId, Instant.now(), UUID.randomUUID(),
                "NT-100203", new BigDecimal("29.99")));

        awaitStatus(orderId, "REFUNDED");
    }

    @Test
    void duplicateEventIsAppliedOnlyOnce() throws Exception {
        var orderId = placeOrder("NT-100204", "NOVA-S", "corr-duplicate");
        var payment = paymentCompleted(orderId);

        send(Topics.PAYMENTS, payment);
        send(Topics.PAYMENTS, payment);
        send(Topics.PROVISIONING, new ServiceActivated(UUID.randomUUID(), orderId, Instant.now(), "0888123456",
                "NOVA-S", "8935901000000000011"));

        awaitStatus(orderId, "ACTIVE");
        var details = orderJson(orderId);
        assertThat(JsonPath.<List<String>>read(details, "$.statusHistory[*].status"))
                .containsExactly("PENDING", "PAID", "ACTIVE");
        assertThat(JsonPath.<List<String>>read(details, "$.timeline[*].eventType")).hasSize(3);
    }

    @Test
    void rejectedPaymentIsVisibleInTheStatusFilter() throws Exception {
        var orderId = placeOrder("NT-100209", "NOVA-XL", "corr-rejected");

        send(Topics.PAYMENTS, new PaymentFailed(UUID.randomUUID(), orderId, Instant.now(), "NT-100209",
                "CREDIT_CHECK_FAILED"));

        awaitStatus(orderId, "REJECTED");
        var page = mockMvc.perform(get("/api/v1/orders").param("status", "REJECTED").param("size", "100"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<List<String>>read(page, "$.content[*].id")).contains(orderId.toString());
        assertThat(JsonPath.<List<String>>read(page, "$.content[*].status")).containsOnly("REJECTED");
    }

    @Test
    void poisonMessageGoesStraightToTheDeadLetterTopic() {
        var key = UUID.randomUUID().toString();

        sendRaw(Topics.PAYMENTS, key, "{not json");

        var deadLetter = awaitRecord(Topics.deadLetter(Topics.PAYMENTS, "order-service"),
                candidate -> key.equals(candidate.key()));
        assertThat(deadLetter.value()).isEqualTo("{not json");
        assertThat(deadLetter.headers().lastHeader("kafka_dlt-exception-fqcn")).isNotNull();
    }

    @Test
    void eventForAnUnknownOrderGoesToTheDeadLetterTopic() throws Exception {
        var unknownOrderId = UUID.randomUUID();

        send(Topics.PROVISIONING, new ServiceActivated(UUID.randomUUID(), unknownOrderId, Instant.now(),
                "0888123456", "NOVA-S", "8935901000000000029"));

        var deadLetter = awaitRecord(Topics.deadLetter(Topics.PROVISIONING, "order-service"),
                candidate -> unknownOrderId.toString().equals(candidate.key()));
        assertThat(deadLetter.value()).contains("ServiceActivated");
    }

    @Test
    void invalidOrderRequestIsRejectedWithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":"42","planCode":"NOVA-S","phoneNumber":"12345"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").exists())
                .andExpect(jsonPath("$.errors.phoneNumber").exists());
    }

    @Test
    void unknownPlanAndUnknownOrderAreReported() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":"NT-100205","planCode":"NOVA-Q","phoneNumber":"0888123456"}
                                """))
                .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(get("/api/v1/orders/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void plansAreListedFromTheCheapest() throws Exception {
        mockMvc.perform(get("/api/v1/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("NOVA-S"))
                .andExpect(jsonPath("$.length()").value(4));
    }

    private UUID placeOrder(String customerId, String planCode, String correlationId) throws Exception {
        var response = mockMvc.perform(post("/api/v1/orders")
                        .header(EventHeaders.CORRELATION_ID, correlationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":"%s","planCode":"%s","phoneNumber":"0888123456"}
                                """.formatted(customerId, planCode)))
                .andExpect(status().isAccepted())
                .andExpect(header().string(EventHeaders.CORRELATION_ID, correlationId))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(JsonPath.read(response, "$.orderId"));
    }

    private PaymentCompleted paymentCompleted(UUID orderId) {
        return new PaymentCompleted(UUID.randomUUID(), orderId, Instant.now(), UUID.randomUUID(), "NT-100201",
                "NOVA-M", "0888123456", new BigDecimal("29.99"));
    }

    private void awaitStatus(UUID orderId, String expected) {
        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> assertThat(JsonPath.<String>read(orderJson(orderId), "$.status"))
                        .isEqualTo(expected));
    }

    private String orderJson(UUID orderId) throws Exception {
        return mockMvc.perform(get("/api/v1/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }
}

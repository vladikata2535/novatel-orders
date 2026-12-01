package com.vdobrev.novatel.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vdobrev.novatel.events.PaymentCompleted;
import com.vdobrev.novatel.events.PaymentFailed;
import com.vdobrev.novatel.events.PaymentRefunded;
import com.vdobrev.novatel.events.ServiceActivated;
import com.vdobrev.novatel.events.Topics;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

class NotificationFlowIT extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void activatedServiceSendsAnSmsToTheNewNumber() throws Exception {
        var activated = new ServiceActivated(UUID.randomUUID(), UUID.randomUUID(), Instant.now(), "0888123456",
                "NOVA-M", "89359010000000000039");

        send(Topics.PROVISIONING, activated);

        var notifications = awaitNotifications(activated.orderId(), 1);
        assertThat(JsonPath.<String>read(notifications, "$[0].channel")).isEqualTo("SMS");
        assertThat(JsonPath.<String>read(notifications, "$[0].recipient")).isEqualTo("0888123456");
        assertThat(JsonPath.<String>read(notifications, "$[0].message")).contains("NOVA-M", "89359010000000000039");
    }

    @Test
    void failedAndRefundedPaymentsSendEmails() throws Exception {
        var rejectedOrder = UUID.randomUUID();
        var refundedOrder = UUID.randomUUID();

        send(Topics.PAYMENTS, new PaymentFailed(UUID.randomUUID(), rejectedOrder, Instant.now(), "NT-100209",
                "CREDIT_CHECK_FAILED"));
        send(Topics.PAYMENTS, new PaymentRefunded(UUID.randomUUID(), refundedOrder, Instant.now(), UUID.randomUUID(),
                "NT-100203", new BigDecimal("29.99")));

        var rejected = awaitNotifications(rejectedOrder, 1);
        assertThat(JsonPath.<String>read(rejected, "$[0].channel")).isEqualTo("EMAIL");
        assertThat(JsonPath.<String>read(rejected, "$[0].message")).contains("credit check");
        var refunded = awaitNotifications(refundedOrder, 1);
        assertThat(JsonPath.<String>read(refunded, "$[0].recipient")).isEqualTo("NT-100203");
        assertThat(JsonPath.<String>read(refunded, "$[0].message")).contains("29.99 EUR");
    }

    @Test
    void duplicateEventSendsOneNotificationAndIntermediateEventsSendNone() throws Exception {
        var orderId = UUID.randomUUID();
        var activated = new ServiceActivated(UUID.randomUUID(), orderId, Instant.now(), "0888123456", "NOVA-S",
                "89359010000000000047");

        send(Topics.PAYMENTS, new PaymentCompleted(UUID.randomUUID(), orderId, Instant.now(), UUID.randomUUID(),
                "NT-100201", "NOVA-S", "0888123456", new BigDecimal("15.99")));
        send(Topics.PROVISIONING, activated);
        send(Topics.PROVISIONING, activated);

        awaitNotifications(orderId, 1);
        await().during(Duration.ofSeconds(3)).atMost(Duration.ofSeconds(5))
                .until(() -> JsonPath.<List<Object>>read(notificationsJson(orderId), "$").size() == 1);
    }

    @Test
    void poisonMessageGoesStraightToTheDeadLetterTopic() {
        var key = UUID.randomUUID().toString();

        sendRaw(Topics.PROVISIONING, key, "null");

        var deadLetter = awaitRecord(Topics.deadLetter(Topics.PROVISIONING, "notification-service"),
                candidate -> key.equals(candidate.key()));
        assertThat(deadLetter.value()).isEqualTo("null");
    }

    private String awaitNotifications(UUID orderId, int expected) {
        return await().atMost(Duration.ofSeconds(30)).until(
                () -> notificationsJson(orderId),
                json -> JsonPath.<List<Object>>read(json, "$").size() >= expected);
    }

    private String notificationsJson(UUID orderId) throws Exception {
        return mockMvc.perform(get("/api/v1/notifications").param("orderId", orderId.toString()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }
}

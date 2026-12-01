package com.vdobrev.novatel.provisioning;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.vdobrev.novatel.events.EventHeaders;
import com.vdobrev.novatel.events.EventIds;
import com.vdobrev.novatel.events.PaymentCompleted;
import com.vdobrev.novatel.events.PaymentFailed;
import com.vdobrev.novatel.events.ServiceActivated;
import com.vdobrev.novatel.events.Topics;
import com.vdobrev.novatel.provisioning.persistence.ActivationRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ProvisioningFlowIT extends IntegrationTest {

    @Autowired
    private ActivationRepository activations;

    @Test
    void paidOrderIsActivatedWithANewSimCard() throws Exception {
        var payment = paymentCompleted("0888123456");

        send(Topics.PAYMENTS, payment, "corr-provisioning");

        var expectedEventId = EventIds.derivedFrom(payment.eventId(), ServiceActivated.class);
        var record = awaitRecord(Topics.PROVISIONING, candidate -> candidate.value().contains(expectedEventId.toString()));
        assertThat(record.key()).isEqualTo(payment.orderId().toString());
        assertThat(header(record, EventHeaders.CORRELATION_ID)).isEqualTo("corr-provisioning");
        assertThat(JsonPath.<String>read(record.value(), "$.iccid")).hasSize(20).startsWith("8935901");
        assertThat(activations.findByOrderId(payment.orderId())).hasValueSatisfying(activation -> {
            assertThat(activation.getStatus()).isEqualTo("ACTIVATED");
            assertThat(activation.getIccid()).isEqualTo(JsonPath.read(record.value(), "$.iccid"));
        });
    }

    @Test
    void reservedNumberCannotBeActivated() throws Exception {
        var payment = paymentCompleted("0899123456");

        send(Topics.PAYMENTS, payment);

        var record = awaitRecord(Topics.PROVISIONING, candidate -> candidate.key().equals(payment.orderId().toString()));
        assertThat(record.value()).contains("\"type\":\"ActivationFailed\"", "\"reason\":\"NUMBER_RESERVED\"");
        assertThat(activations.findByOrderId(payment.orderId()))
                .hasValueSatisfying(activation -> assertThat(activation.getStatus()).isEqualTo("FAILED"));
    }

    @Test
    void duplicatePaymentActivatesTheSimOnce() throws Exception {
        var payment = paymentCompleted("0888123457");

        send(Topics.PAYMENTS, payment);
        send(Topics.PAYMENTS, payment);

        var records = collectFor(Topics.PROVISIONING,
                candidate -> candidate.key().equals(payment.orderId().toString()), Duration.ofSeconds(6));
        assertThat(records).hasSize(1);
    }

    @Test
    void failedPaymentDoesNotTriggerProvisioning() throws Exception {
        var failed = new PaymentFailed(UUID.randomUUID(), UUID.randomUUID(), Instant.now(), "NT-100209",
                "CREDIT_CHECK_FAILED");

        send(Topics.PAYMENTS, failed);

        var records = collectFor(Topics.PROVISIONING,
                candidate -> candidate.key().equals(failed.orderId().toString()), Duration.ofSeconds(4));
        assertThat(records).isEmpty();
        assertThat(activations.existsByOrderId(failed.orderId())).isFalse();
    }

    @Test
    void poisonMessageGoesStraightToTheDeadLetterTopic() {
        var key = UUID.randomUUID().toString();

        sendRaw(Topics.PAYMENTS, key, "{\"type\":\"PaymentCompleted\"}");

        var deadLetter = awaitRecord(Topics.deadLetter(Topics.PAYMENTS, "provisioning-service"),
                candidate -> key.equals(candidate.key()));
        assertThat(deadLetter.value()).isEqualTo("{\"type\":\"PaymentCompleted\"}");
    }

    private static PaymentCompleted paymentCompleted(String phoneNumber) {
        return new PaymentCompleted(UUID.randomUUID(), UUID.randomUUID(), Instant.now(), UUID.randomUUID(),
                "NT-100201", "NOVA-M", phoneNumber, new BigDecimal("29.99"));
    }
}

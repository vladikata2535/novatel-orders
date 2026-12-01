package com.vdobrev.novatel.billing;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.vdobrev.novatel.billing.domain.PaymentStatus;
import com.vdobrev.novatel.billing.persistence.PaymentRepository;
import com.vdobrev.novatel.events.EventHeaders;
import com.vdobrev.novatel.events.EventIds;
import com.vdobrev.novatel.events.OrderCreated;
import com.vdobrev.novatel.events.PaymentCompleted;
import com.vdobrev.novatel.events.RefundRequested;
import com.vdobrev.novatel.events.Topics;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class BillingFlowIT extends IntegrationTest {

    @Autowired
    private PaymentRepository payments;

    @Test
    void approvedOrderIsChargedAndPublishedWithTheSameCorrelationId() throws Exception {
        var order = orderCreated("NT-100201", "44.99");

        send(Topics.ORDERS, order, "corr-billing");

        var expectedEventId = EventIds.derivedFrom(order.eventId(), PaymentCompleted.class);
        var record = awaitRecord(Topics.PAYMENTS, candidate -> candidate.value().contains(expectedEventId.toString()));
        assertThat(record.key()).isEqualTo(order.orderId().toString());
        assertThat(record.value()).contains("\"type\":\"PaymentCompleted\"", "\"amount\":44.99");
        assertThat(header(record, EventHeaders.CORRELATION_ID)).isEqualTo("corr-billing");
        assertThat(payments.findByOrderId(order.orderId())).hasValueSatisfying(payment -> {
            assertThat(payment.getStatus()).isEqualTo(PaymentStatus.COMPLETED);
            assertThat(payment.getAmount()).isEqualByComparingTo("44.99");
        });
    }

    @Test
    void expensivePlanForARiskyCustomerFailsTheCreditCheck() throws Exception {
        var order = orderCreated("NT-100209", "59.99");

        send(Topics.ORDERS, order);

        var record = awaitRecord(Topics.PAYMENTS, candidate -> candidate.key().equals(order.orderId().toString()));
        assertThat(record.value()).contains("\"type\":\"PaymentFailed\"", "\"reason\":\"CREDIT_CHECK_FAILED\"");
        assertThat(payments.findByOrderId(order.orderId()))
                .hasValueSatisfying(payment -> assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED));
    }

    @Test
    void duplicateOrderIsChargedOnceAndRefundReversesThePayment() throws Exception {
        var order = orderCreated("NT-100202", "29.99");

        send(Topics.ORDERS, order);
        send(Topics.ORDERS, order);
        send(Topics.ORDERS, new RefundRequested(UUID.randomUUID(), order.orderId(), Instant.now(), "ACTIVATION_FAILED"));

        var records = awaitRecords(Topics.PAYMENTS,
                candidate -> candidate.key().equals(order.orderId().toString()),
                matched -> matched.stream().anyMatch(record -> record.value().contains("PaymentRefunded")));
        assertThat(records).extracting(record -> JsonPath.<String>read(record.value(), "$.type"))
                .containsExactly("PaymentCompleted", "PaymentRefunded");
        assertThat(payments.findByOrderId(order.orderId()))
                .hasValueSatisfying(payment -> assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED));
    }

    @Test
    void refundForAnOrderThatWasNeverChargedGoesToTheDeadLetterTopic() throws Exception {
        var refund = new RefundRequested(UUID.randomUUID(), UUID.randomUUID(), Instant.now(), "ACTIVATION_FAILED");

        send(Topics.ORDERS, refund);

        var deadLetter = awaitRecord(Topics.deadLetter(Topics.ORDERS, "billing-service"),
                candidate -> candidate.key().equals(refund.orderId().toString()));
        assertThat(deadLetter.value()).contains("RefundRequested");
    }

    @Test
    void poisonMessageGoesStraightToTheDeadLetterTopic() {
        var key = UUID.randomUUID().toString();

        sendRaw(Topics.ORDERS, key, "[1, 2, 3]");

        var deadLetter = awaitRecord(Topics.deadLetter(Topics.ORDERS, "billing-service"),
                candidate -> key.equals(candidate.key()));
        assertThat(deadLetter.value()).isEqualTo("[1, 2, 3]");
    }

    private static OrderCreated orderCreated(String customerId, String price) {
        return new OrderCreated(UUID.randomUUID(), UUID.randomUUID(), Instant.now(), customerId, "NOVA-L",
                new BigDecimal(price), "0888123456");
    }
}

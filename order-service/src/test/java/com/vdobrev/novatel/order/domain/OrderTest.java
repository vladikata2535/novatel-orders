package com.vdobrev.novatel.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class OrderTest {

    private static final Instant PLACED_AT = Instant.parse("2026-03-01T10:00:00Z");
    private static final Plan NOVA_M = new Plan("NOVA-M", "Nova M", new BigDecimal("29.99"), 40, "40 GB");

    @Test
    void newOrderIsPendingWithThePlanPrice() {
        var order = Order.place("NT-100201", NOVA_M, "0888123456", PLACED_AT);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getMonthlyPrice()).isEqualByComparingTo("29.99");
        assertThat(order.getStatusHistory()).extracting(OrderStatusChange::getStatus)
                .containsExactly(OrderStatus.PENDING);
    }

    @Test
    void allowedTransitionChangesStatusAndExtendsHistory() {
        var order = Order.place("NT-100201", NOVA_M, "0888123456", PLACED_AT);
        var paidAt = PLACED_AT.plusSeconds(2);

        var moved = order.moveTo(OrderStatus.PAID, paidAt);

        assertThat(moved).isTrue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(order.getUpdatedAt()).isEqualTo(paidAt);
        assertThat(order.getStatusHistory()).extracting(OrderStatusChange::getStatus)
                .containsExactly(OrderStatus.PENDING, OrderStatus.PAID);
    }

    @Test
    void forbiddenTransitionLeavesTheOrderUntouched() {
        var order = Order.place("NT-100201", NOVA_M, "0888123456", PLACED_AT);

        var moved = order.moveTo(OrderStatus.ACTIVE, PLACED_AT.plusSeconds(2));

        assertThat(moved).isFalse();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getUpdatedAt()).isEqualTo(PLACED_AT);
        assertThat(order.getStatusHistory()).hasSize(1);
    }
}

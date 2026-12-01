package com.vdobrev.novatel.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class OrderStatusTest {

    @ParameterizedTest
    @CsvSource({
            "PENDING, PAID",
            "PENDING, REJECTED",
            "PAID, ACTIVE",
            "PAID, FAILED",
            "FAILED, REFUNDED"
    })
    void allowsTheSagaTransitions(OrderStatus from, OrderStatus to) {
        assertThat(from.canMoveTo(to)).isTrue();
    }

    @ParameterizedTest
    @CsvSource({
            "PENDING, ACTIVE",
            "PENDING, FAILED",
            "PENDING, REFUNDED",
            "PAID, PAID",
            "PAID, REJECTED",
            "ACTIVE, FAILED",
            "REJECTED, PAID",
            "FAILED, ACTIVE",
            "REFUNDED, PAID"
    })
    void rejectsTransitionsOutsideTheSaga(OrderStatus from, OrderStatus to) {
        assertThat(from.canMoveTo(to)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"ACTIVE", "REJECTED", "REFUNDED"})
    void finalStatusesAllowNoFurtherTransition(OrderStatus status) {
        assertThat(status.isFinal()).isTrue();
        assertThat(EnumSet.allOf(OrderStatus.class)).noneMatch(status::canMoveTo);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"PENDING", "PAID", "FAILED"})
    void intermediateStatusesAreNotFinal(OrderStatus status) {
        assertThat(status.isFinal()).isFalse();
    }
}

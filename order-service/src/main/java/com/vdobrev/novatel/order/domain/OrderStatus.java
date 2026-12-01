package com.vdobrev.novatel.order.domain;

import java.util.Set;

public enum OrderStatus {
    PENDING,
    PAID,
    ACTIVE,
    REJECTED,
    FAILED,
    REFUNDED;

    public boolean canMoveTo(OrderStatus next) {
        return allowedNext().contains(next);
    }

    public boolean isFinal() {
        return allowedNext().isEmpty();
    }

    private Set<OrderStatus> allowedNext() {
        return switch (this) {
            case PENDING -> Set.of(PAID, REJECTED);
            case PAID -> Set.of(ACTIVE, FAILED);
            case FAILED -> Set.of(REFUNDED);
            case ACTIVE, REJECTED, REFUNDED -> Set.of();
        };
    }
}

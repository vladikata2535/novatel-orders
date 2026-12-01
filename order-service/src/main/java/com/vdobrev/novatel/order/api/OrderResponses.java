package com.vdobrev.novatel.order.api;

import com.vdobrev.novatel.order.domain.Order;
import com.vdobrev.novatel.order.domain.OrderStatus;
import com.vdobrev.novatel.order.domain.Plan;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;

final class OrderResponses {

    private OrderResponses() {
    }

    record OrderAccepted(UUID orderId, OrderStatus status) {
    }

    record StatusChange(OrderStatus status, Instant changedAt) {
    }

    record OrderDetails(
            UUID id,
            String customerId,
            String planCode,
            String phoneNumber,
            BigDecimal monthlyPrice,
            OrderStatus status,
            Instant createdAt,
            Instant updatedAt,
            List<StatusChange> statusHistory,
            List<EventView> timeline
    ) {
    }

    record OrderSummary(
            UUID id,
            String customerId,
            String planCode,
            String phoneNumber,
            OrderStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    record PlanView(String code, String name, BigDecimal monthlyPrice, int dataGb, String description) {
    }

    record PageView<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
    }

    static OrderDetails details(Order order, List<EventView> timeline) {
        return new OrderDetails(
                order.getId(),
                order.getCustomerId(),
                order.getPlanCode(),
                order.getPhoneNumber(),
                order.getMonthlyPrice(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                order.getStatusHistory().stream()
                        .map(change -> new StatusChange(change.getStatus(), change.getChangedAt()))
                        .toList(),
                timeline);
    }

    static PageView<OrderSummary> page(Page<Order> orders) {
        return new PageView<>(
                orders.map(OrderResponses::summary).getContent(),
                orders.getNumber(),
                orders.getSize(),
                orders.getTotalElements(),
                orders.getTotalPages());
    }

    static PlanView plan(Plan plan) {
        return new PlanView(plan.getCode(), plan.getName(), plan.getMonthlyPrice(), plan.getDataGb(),
                plan.getDescription());
    }

    private static OrderSummary summary(Order order) {
        return new OrderSummary(
                order.getId(),
                order.getCustomerId(),
                order.getPlanCode(),
                order.getPhoneNumber(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getUpdatedAt());
    }
}

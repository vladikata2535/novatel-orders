package com.vdobrev.novatel.order.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "customer_order")
public class Order {

    @Id
    private UUID id;

    private String customerId;

    private String planCode;

    private String phoneNumber;

    private BigDecimal monthlyPrice;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private Instant createdAt;

    private Instant updatedAt;

    @Version
    private Long version;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @OrderBy("changedAt asc, id asc")
    private List<OrderStatusChange> statusHistory = new ArrayList<>();

    protected Order() {
    }

    public static Order place(String customerId, Plan plan, String phoneNumber, Instant placedAt) {
        var order = new Order();
        order.id = UUID.randomUUID();
        order.customerId = customerId;
        order.planCode = plan.getCode();
        order.phoneNumber = phoneNumber;
        order.monthlyPrice = plan.getMonthlyPrice();
        order.status = OrderStatus.PENDING;
        order.createdAt = placedAt;
        order.updatedAt = placedAt;
        order.statusHistory.add(new OrderStatusChange(order, OrderStatus.PENDING, placedAt));
        return order;
    }

    public boolean moveTo(OrderStatus next, Instant changedAt) {
        if (!status.canMoveTo(next)) {
            return false;
        }
        status = next;
        updatedAt = changedAt;
        statusHistory.add(new OrderStatusChange(this, next, changedAt));
        return true;
    }

    public UUID getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getPlanCode() {
        return planCode;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public BigDecimal getMonthlyPrice() {
        return monthlyPrice;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<OrderStatusChange> getStatusHistory() {
        return Collections.unmodifiableList(statusHistory);
    }
}

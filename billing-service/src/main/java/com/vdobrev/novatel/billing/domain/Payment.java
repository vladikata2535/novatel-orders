package com.vdobrev.novatel.billing.domain;

import com.vdobrev.novatel.events.OrderCreated;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
public class Payment {

    @Id
    private UUID id;

    private UUID orderId;

    private String customerId;

    private String planCode;

    private String phoneNumber;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private String failureReason;

    private Instant createdAt;

    private Instant updatedAt;

    protected Payment() {
    }

    static Payment completed(OrderCreated order, Instant at) {
        return create(order, PaymentStatus.COMPLETED, null, at);
    }

    static Payment failed(OrderCreated order, String reason, Instant at) {
        return create(order, PaymentStatus.FAILED, reason, at);
    }

    private static Payment create(OrderCreated order, PaymentStatus status, String failureReason, Instant at) {
        var payment = new Payment();
        payment.id = UUID.randomUUID();
        payment.orderId = order.orderId();
        payment.customerId = order.customerId();
        payment.planCode = order.planCode();
        payment.phoneNumber = order.phoneNumber();
        payment.amount = order.monthlyPrice();
        payment.status = status;
        payment.failureReason = failureReason;
        payment.createdAt = at;
        payment.updatedAt = at;
        return payment;
    }

    boolean refund(Instant at) {
        if (status != PaymentStatus.COMPLETED) {
            return false;
        }
        status = PaymentStatus.REFUNDED;
        updatedAt = at;
        return true;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrderId() {
        return orderId;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentStatus getStatus() {
        return status;
    }
}

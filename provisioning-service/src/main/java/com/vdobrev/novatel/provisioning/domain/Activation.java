package com.vdobrev.novatel.provisioning.domain;

import com.vdobrev.novatel.events.PaymentCompleted;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

@Entity
public class Activation {

    @Id
    private UUID id;

    private UUID orderId;

    private String phoneNumber;

    private String planCode;

    private String status;

    private String iccid;

    private String failureReason;

    private Instant createdAt;

    protected Activation() {
    }

    static Activation of(PaymentCompleted payment, ActivationOutcome outcome, Instant at) {
        var activation = new Activation();
        activation.id = UUID.randomUUID();
        activation.orderId = payment.orderId();
        activation.phoneNumber = payment.phoneNumber();
        activation.planCode = payment.planCode();
        activation.createdAt = at;
        switch (outcome) {
            case ActivationOutcome.Activated activated -> {
                activation.status = "ACTIVATED";
                activation.iccid = activated.iccid();
            }
            case ActivationOutcome.Rejected rejected -> {
                activation.status = "FAILED";
                activation.failureReason = rejected.reason();
            }
        }
        return activation;
    }

    public String getStatus() {
        return status;
    }

    public String getIccid() {
        return iccid;
    }
}

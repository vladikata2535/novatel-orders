package com.vdobrev.novatel.notification.domain;

import com.vdobrev.novatel.events.ActivationFailed;
import com.vdobrev.novatel.events.NovatelEvent;
import com.vdobrev.novatel.events.OrderEvent;
import com.vdobrev.novatel.events.PaymentCompleted;
import com.vdobrev.novatel.events.PaymentFailed;
import com.vdobrev.novatel.events.PaymentRefunded;
import com.vdobrev.novatel.events.ServiceActivated;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class NotificationComposer {

    record Draft(Channel channel, String recipient, String message) {
    }

    Optional<Draft> compose(NovatelEvent event) {
        return switch (event) {
            case ServiceActivated activated -> Optional.of(new Draft(
                    Channel.SMS,
                    activated.phoneNumber(),
                    "Your NovaTel plan %s is active on %s. SIM card %s is ready to use."
                            .formatted(activated.planCode(), activated.phoneNumber(), activated.iccid())));
            case PaymentFailed failed -> Optional.of(new Draft(
                    Channel.EMAIL,
                    failed.customerId(),
                    "We could not complete order %s: %s."
                            .formatted(reference(failed.orderId()), describe(failed.reason()))));
            case PaymentRefunded refunded -> Optional.of(new Draft(
                    Channel.EMAIL,
                    refunded.customerId(),
                    "Order %s could not be activated. We refunded %s EUR to your account."
                            .formatted(reference(refunded.orderId()), refunded.amount().toPlainString())));
            case PaymentCompleted completed -> Optional.empty();
            case ActivationFailed failed -> Optional.empty();
            case OrderEvent own -> Optional.empty();
        };
    }

    private static String reference(UUID orderId) {
        return orderId.toString().substring(0, 8).toUpperCase();
    }

    private static String describe(String reason) {
        return switch (reason) {
            case "CREDIT_CHECK_FAILED" -> "the credit check for this plan was not successful";
            default -> reason.toLowerCase().replace('_', ' ');
        };
    }
}

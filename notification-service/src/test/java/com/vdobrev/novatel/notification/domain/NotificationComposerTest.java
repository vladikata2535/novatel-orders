package com.vdobrev.novatel.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.vdobrev.novatel.events.ActivationFailed;
import com.vdobrev.novatel.events.PaymentFailed;
import com.vdobrev.novatel.events.PaymentRefunded;
import com.vdobrev.novatel.events.ServiceActivated;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationComposerTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");
    private static final UUID ORDER_ID = UUID.fromString("3f2b9c1a-0000-4000-8000-000000000001");

    private final NotificationComposer composer = new NotificationComposer();

    @Test
    void activationIsAnnouncedBySmsToTheActivatedNumber() {
        var draft = composer.compose(new ServiceActivated(UUID.randomUUID(), ORDER_ID, NOW, "0888123456", "NOVA-L",
                "89359010000000000039"));

        assertThat(draft).contains(new NotificationComposer.Draft(Channel.SMS, "0888123456",
                "Your NovaTel plan NOVA-L is active on 0888123456. SIM card 89359010000000000039 is ready to use."));
    }

    @Test
    void failedCreditCheckIsExplainedByEmail() {
        var draft = composer.compose(new PaymentFailed(UUID.randomUUID(), ORDER_ID, NOW, "NT-100209",
                "CREDIT_CHECK_FAILED"));

        assertThat(draft).contains(new NotificationComposer.Draft(Channel.EMAIL, "NT-100209",
                "We could not complete order 3F2B9C1A: the credit check for this plan was not successful."));
    }

    @Test
    void refundStatesTheRefundedAmount() {
        var draft = composer.compose(new PaymentRefunded(UUID.randomUUID(), ORDER_ID, NOW, UUID.randomUUID(),
                "NT-100203", new BigDecimal("44.99")));

        assertThat(draft).contains(new NotificationComposer.Draft(Channel.EMAIL, "NT-100203",
                "Order 3F2B9C1A could not be activated. We refunded 44.99 EUR to your account."));
    }

    @Test
    void failedActivationIsLeftToTheRefundNotification() {
        assertThat(composer.compose(new ActivationFailed(UUID.randomUUID(), ORDER_ID, NOW, "0888123456",
                "NETWORK_TIMEOUT"))).isEmpty();
    }
}

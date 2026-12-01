package com.vdobrev.novatel.billing.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.vdobrev.novatel.billing.config.BillingProperties;
import java.math.BigDecimal;
import java.time.Duration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CreditCheckTest {

    private final CreditCheck creditCheck = new CreditCheck(
            new BillingProperties(new BigDecimal("40.00"), Duration.ofSeconds(10)));

    @ParameterizedTest
    @CsvSource({
            "NT-100209, 44.99",
            "NT-100219, 59.99"
    })
    void rejectsPlansAboveTheLimitForCustomersEndingInNine(String customerId, BigDecimal price) {
        assertThat(creditCheck.rejectionReason(customerId, price)).contains("CREDIT_CHECK_FAILED");
    }

    @ParameterizedTest
    @CsvSource({
            "NT-100201, 59.99",
            "NT-100209, 29.99",
            "NT-100209, 40.00",
            "NT-100290, 44.99"
    })
    void approvesEveryOtherCombination(String customerId, BigDecimal price) {
        assertThat(creditCheck.rejectionReason(customerId, price)).isEmpty();
    }
}

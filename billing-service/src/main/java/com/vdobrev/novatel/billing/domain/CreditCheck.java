package com.vdobrev.novatel.billing.domain;

import com.vdobrev.novatel.billing.config.BillingProperties;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class CreditCheck {

    static final String CREDIT_CHECK_FAILED = "CREDIT_CHECK_FAILED";

    private final BigDecimal priceLimit;

    public CreditCheck(BillingProperties properties) {
        this.priceLimit = properties.creditCheckPriceLimit();
    }

    public Optional<String> rejectionReason(String customerId, BigDecimal monthlyPrice) {
        var aboveLimit = monthlyPrice.compareTo(priceLimit) > 0;
        var riskyCustomer = customerId.endsWith("9");
        return aboveLimit && riskyCustomer ? Optional.of(CREDIT_CHECK_FAILED) : Optional.empty();
    }
}

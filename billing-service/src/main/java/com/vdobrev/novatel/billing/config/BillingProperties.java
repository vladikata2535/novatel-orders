package com.vdobrev.novatel.billing.config;

import java.math.BigDecimal;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("billing")
public record BillingProperties(BigDecimal creditCheckPriceLimit, Duration publishTimeout) {
}

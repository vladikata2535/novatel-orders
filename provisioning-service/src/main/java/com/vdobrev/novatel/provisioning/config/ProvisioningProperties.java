package com.vdobrev.novatel.provisioning.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("provisioning")
public record ProvisioningProperties(
        double failureRate,
        Duration minActivationDelay,
        Duration maxActivationDelay,
        List<String> reservedNumberPrefixes,
        Duration publishTimeout
) {
}

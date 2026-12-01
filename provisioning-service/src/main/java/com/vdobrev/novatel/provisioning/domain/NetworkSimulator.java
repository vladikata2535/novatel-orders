package com.vdobrev.novatel.provisioning.domain;

import com.vdobrev.novatel.provisioning.config.ProvisioningProperties;
import java.util.random.RandomGenerator;
import org.springframework.stereotype.Component;

@Component
public class NetworkSimulator {

    static final String NUMBER_RESERVED = "NUMBER_RESERVED";
    static final String NETWORK_TIMEOUT = "NETWORK_TIMEOUT";

    private final ProvisioningProperties properties;
    private final IccidGenerator iccidGenerator;
    private final RandomGenerator random;

    public NetworkSimulator(ProvisioningProperties properties, IccidGenerator iccidGenerator, RandomGenerator random) {
        this.properties = properties;
        this.iccidGenerator = iccidGenerator;
        this.random = random;
    }

    public ActivationOutcome activate(String phoneNumber) {
        waitForTheNetwork();
        if (properties.reservedNumberPrefixes().stream().anyMatch(phoneNumber::startsWith)) {
            return new ActivationOutcome.Rejected(NUMBER_RESERVED);
        }
        if (random.nextDouble() < properties.failureRate()) {
            return new ActivationOutcome.Rejected(NETWORK_TIMEOUT);
        }
        return new ActivationOutcome.Activated(iccidGenerator.next());
    }

    private void waitForTheNetwork() {
        var min = properties.minActivationDelay().toMillis();
        var max = properties.maxActivationDelay().toMillis();
        try {
            Thread.sleep(random.nextLong(min, max + 1));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while activating", e);
        }
    }
}

package com.vdobrev.novatel.provisioning.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.vdobrev.novatel.provisioning.config.ProvisioningProperties;
import java.time.Duration;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class NetworkSimulatorTest {

    @Test
    void reservedNumbersAreAlwaysRejected() {
        var network = simulator(0.0);

        assertThat(network.activate("0899123456")).isEqualTo(new ActivationOutcome.Rejected("NUMBER_RESERVED"));
        assertThat(network.activate("+359899123456")).isEqualTo(new ActivationOutcome.Rejected("NUMBER_RESERVED"));
    }

    @Test
    void failureRateOfOneRejectsEveryActivation() {
        assertThat(simulator(1.0).activate("0888123456"))
                .isEqualTo(new ActivationOutcome.Rejected("NETWORK_TIMEOUT"));
    }

    @Test
    void failureRateOfZeroActivatesEveryOrdinaryNumber() {
        assertThat(simulator(0.0).activate("0888123456"))
                .isInstanceOfSatisfying(ActivationOutcome.Activated.class,
                        activated -> assertThat(activated.iccid()).hasSize(20));
    }

    private static NetworkSimulator simulator(double failureRate) {
        var random = new Random(7);
        var properties = new ProvisioningProperties(failureRate, Duration.ZERO, Duration.ZERO,
                List.of("0899", "+359899"), Duration.ofSeconds(10));
        return new NetworkSimulator(properties, new IccidGenerator(random), random);
    }
}

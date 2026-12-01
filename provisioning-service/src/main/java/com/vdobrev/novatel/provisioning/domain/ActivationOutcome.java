package com.vdobrev.novatel.provisioning.domain;

public sealed interface ActivationOutcome {

    record Activated(String iccid) implements ActivationOutcome {
    }

    record Rejected(String reason) implements ActivationOutcome {
    }
}

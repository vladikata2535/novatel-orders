package com.vdobrev.novatel.events;

import com.fasterxml.jackson.annotation.JsonSubTypes;

@JsonSubTypes({
        @JsonSubTypes.Type(value = ServiceActivated.class, name = "ServiceActivated"),
        @JsonSubTypes.Type(value = ActivationFailed.class, name = "ActivationFailed")
})
public sealed interface ProvisioningEvent extends NovatelEvent permits ServiceActivated, ActivationFailed {

    @Override
    default String source() {
        return "provisioning-service";
    }
}

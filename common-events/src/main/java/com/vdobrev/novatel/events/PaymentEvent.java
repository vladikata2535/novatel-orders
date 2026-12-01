package com.vdobrev.novatel.events;

import com.fasterxml.jackson.annotation.JsonSubTypes;

@JsonSubTypes({
        @JsonSubTypes.Type(value = PaymentCompleted.class, name = "PaymentCompleted"),
        @JsonSubTypes.Type(value = PaymentFailed.class, name = "PaymentFailed"),
        @JsonSubTypes.Type(value = PaymentRefunded.class, name = "PaymentRefunded")
})
public sealed interface PaymentEvent extends NovatelEvent permits PaymentCompleted, PaymentFailed, PaymentRefunded {

    @Override
    default String source() {
        return "billing-service";
    }
}

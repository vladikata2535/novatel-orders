package com.vdobrev.novatel.events;

import com.fasterxml.jackson.annotation.JsonSubTypes;

@JsonSubTypes({
        @JsonSubTypes.Type(value = OrderCreated.class, name = "OrderCreated"),
        @JsonSubTypes.Type(value = RefundRequested.class, name = "RefundRequested"),
        @JsonSubTypes.Type(value = OrderStatusChanged.class, name = "OrderStatusChanged")
})
public sealed interface OrderEvent extends NovatelEvent permits OrderCreated, RefundRequested, OrderStatusChanged {

    @Override
    default String source() {
        return "order-service";
    }
}

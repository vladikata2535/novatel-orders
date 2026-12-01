package com.vdobrev.novatel.order.api;

import com.vdobrev.novatel.order.domain.PlaceOrderCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

record CreateOrderRequest(
        @NotBlank @Pattern(regexp = "NT-\\d{6}", message = "must look like NT-123456") String customerId,
        @NotBlank String planCode,
        @NotBlank @Pattern(regexp = "(\\+359|0)8[789]\\d{7}", message = "must be a Bulgarian mobile number")
        String phoneNumber
) {

    PlaceOrderCommand toCommand() {
        return new PlaceOrderCommand(customerId, planCode, phoneNumber);
    }
}

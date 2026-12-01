package com.vdobrev.novatel.order.domain;

public record PlaceOrderCommand(String customerId, String planCode, String phoneNumber) {
}

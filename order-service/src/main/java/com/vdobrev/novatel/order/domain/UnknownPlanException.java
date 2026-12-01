package com.vdobrev.novatel.order.domain;

public class UnknownPlanException extends RuntimeException {

    public UnknownPlanException(String planCode) {
        super("Plan " + planCode + " does not exist");
    }
}

package com.vdobrev.novatel.events;

public final class Topics {

    public static final String ORDERS = "orders.events";
    public static final String PAYMENTS = "payments.events";
    public static final String PROVISIONING = "provisioning.events";
    public static final int PARTITIONS = 3;

    private Topics() {
    }

    public static String deadLetter(String topic, String consumerGroup) {
        return topic + "." + consumerGroup + ".DLT";
    }
}

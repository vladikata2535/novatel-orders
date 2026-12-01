package com.vdobrev.novatel.provisioning.messaging;

import java.util.UUID;
import org.slf4j.MDC;

public final class CorrelationContext {

    public static final String MDC_KEY = "correlationId";

    private CorrelationContext() {
    }

    public static String current() {
        return MDC.get(MDC_KEY);
    }

    public static String open(String correlationId) {
        var value = correlationId == null || correlationId.isBlank() ? UUID.randomUUID().toString() : correlationId;
        MDC.put(MDC_KEY, value);
        return value;
    }

    public static void close() {
        MDC.remove(MDC_KEY);
    }
}

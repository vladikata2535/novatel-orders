package com.vdobrev.novatel.order.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("outbox")
public record OutboxProperties(Duration pollInterval, int batchSize, Duration sendTimeout) {
}

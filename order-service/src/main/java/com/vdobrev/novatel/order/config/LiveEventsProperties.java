package com.vdobrev.novatel.order.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("live-events")
public record LiveEventsProperties(Duration emitterTimeout, Duration heartbeatInterval) {
}

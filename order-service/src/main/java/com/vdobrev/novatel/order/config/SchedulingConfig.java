package com.vdobrev.novatel.order.config;

import com.vdobrev.novatel.order.api.LiveEventHub;
import com.vdobrev.novatel.order.messaging.OutboxPublisher;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
class SchedulingConfig implements SchedulingConfigurer {

    private final OutboxPublisher outboxPublisher;
    private final OutboxProperties outboxProperties;
    private final LiveEventHub liveEventHub;
    private final LiveEventsProperties liveEventsProperties;

    SchedulingConfig(OutboxPublisher outboxPublisher, OutboxProperties outboxProperties, LiveEventHub liveEventHub,
                     LiveEventsProperties liveEventsProperties) {
        this.outboxPublisher = outboxPublisher;
        this.outboxProperties = outboxProperties;
        this.liveEventHub = liveEventHub;
        this.liveEventsProperties = liveEventsProperties;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(outboxPublisher::publishPending, outboxProperties.pollInterval());
        registrar.addFixedRateTask(liveEventHub::sendHeartbeat, liveEventsProperties.heartbeatInterval());
    }
}

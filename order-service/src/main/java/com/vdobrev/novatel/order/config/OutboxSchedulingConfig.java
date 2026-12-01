package com.vdobrev.novatel.order.config;

import com.vdobrev.novatel.order.messaging.OutboxPublisher;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
class OutboxSchedulingConfig implements SchedulingConfigurer {

    private final OutboxPublisher outboxPublisher;
    private final OutboxProperties properties;

    OutboxSchedulingConfig(OutboxPublisher outboxPublisher, OutboxProperties properties) {
        this.outboxPublisher = outboxPublisher;
        this.properties = properties;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(outboxPublisher::publishPending, properties.pollInterval());
    }
}

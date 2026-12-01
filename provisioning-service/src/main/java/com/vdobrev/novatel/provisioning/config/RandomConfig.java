package com.vdobrev.novatel.provisioning.config;

import java.util.Random;
import java.util.random.RandomGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class RandomConfig {

    @Bean
    RandomGenerator randomGenerator() {
        return new Random();
    }
}

package io.github.ricardoasouz.referralhub.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * One clock for the whole application. Waiting-time targets are counted in local calendar days,
 * so the zone matters; tests can replace this bean with a fixed clock.
 */
@Configuration(proxyBeanMethods = false)
public class TimeConfig {

    @Bean
    Clock clock(ReferralHubProperties properties) {
        return Clock.system(ZoneId.of(properties.timeZone()));
    }
}

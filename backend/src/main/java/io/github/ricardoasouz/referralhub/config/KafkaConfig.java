package io.github.ricardoasouz.referralhub.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import io.github.ricardoasouz.referralhub.notification.MalformedEventException;

@Configuration(proxyBeanMethods = false)
public class KafkaConfig {

    @Bean
    NewTopic referralEventsTopic(ReferralHubProperties properties) {
        return TopicBuilder.name(properties.kafka().topic()).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic referralEventsDeadLetterTopic(ReferralHubProperties properties) {
        return TopicBuilder.name(properties.kafka().deadLetterTopic()).partitions(3).replicas(1).build();
    }

    /**
     * A record that keeps failing is retried twice and then parked on the dead-letter topic, so one bad
     * message cannot block its partition. Malformed events are not retried at all.
     * Spring Boot attaches this handler to the auto-configured listener container factory.
     */
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate,
                                          ReferralHubProperties properties) {
        String deadLetterTopic = properties.kafka().deadLetterTopic();
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (consumerRecord, exception) -> new TopicPartition(deadLetterTopic, consumerRecord.partition()));
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(1_000L, 2L));
        errorHandler.addNotRetryableExceptions(MalformedEventException.class);
        return errorHandler;
    }
}

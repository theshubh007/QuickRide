package com.quickride.kafka.config;

import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

import java.util.HashMap;
import java.util.Map;

/**
 * Kafka topic configuration for QuickRide platform.
 * Creates topics with appropriate partitions and replication settings.
 */
@Configuration
public class KafkaTopicConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Bean
    public KafkaAdmin kafkaAdmin() {
        Map<String, Object> configs = new HashMap<>();
        configs.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        return new KafkaAdmin(configs);
    }

    /**
     * Ride events topic for ride lifecycle events (created, assigned, started, completed, cancelled).
     * High partition count for scalability with concurrent ride processing.
     */
    @Bean
    public NewTopic rideEventsTopic() {
        return TopicBuilder.name(KafkaTopics.RIDE_EVENTS)
                .partitions(10)
                .replicas(3)
                .config("retention.ms", "604800000") // 7 days retention
                .config("compression.type", "snappy")
                .build();
    }

    /**
     * Location updates topic for real-time driver location tracking.
     * High throughput topic with shorter retention.
     */
    @Bean
    public NewTopic locationUpdatesTopic() {
        return TopicBuilder.name(KafkaTopics.LOCATION_UPDATES)
                .partitions(15)
                .replicas(3)
                .config("retention.ms", "3600000") // 1 hour retention
                .config("compression.type", "snappy")
                .build();
    }

    /**
     * Notifications topic for push notifications, SMS, and email alerts.
     */
    @Bean
    public NewTopic notificationsTopic() {
        return TopicBuilder.name(KafkaTopics.NOTIFICATIONS)
                .partitions(5)
                .replicas(3)
                .config("retention.ms", "86400000") // 24 hours retention
                .config("compression.type", "snappy")
                .build();
    }
}

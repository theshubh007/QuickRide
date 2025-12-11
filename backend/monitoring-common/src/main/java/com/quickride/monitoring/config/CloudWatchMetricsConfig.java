package com.quickride.monitoring.config;

import io.micrometer.cloudwatch2.CloudWatchConfig;
import io.micrometer.cloudwatch2.CloudWatchMeterRegistry;
import io.micrometer.core.instrument.Clock;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cloudwatch.CloudWatchAsyncClient;

import java.time.Duration;
import java.util.Map;

@Configuration
public class CloudWatchMetricsConfig {

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${cloudwatch.namespace:QuickRide}")
    private String namespace;

    @Value("${cloudwatch.enabled:true}")
    private boolean enabled;

    @Value("${cloudwatch.step:60}")
    private int stepSeconds;

    @Value("${aws.region:us-east-1}")
    private String awsRegion;

    @Bean
    public CloudWatchAsyncClient cloudWatchAsyncClient() {
        return CloudWatchAsyncClient.builder()
                .region(Region.of(awsRegion))
                .build();
    }

    @Bean
    public MeterRegistry cloudWatchMeterRegistry(CloudWatchAsyncClient cloudWatchAsyncClient) {
        CloudWatchConfig cloudWatchConfig = new CloudWatchConfig() {
            private final Map<String, String> configuration = Map.of(
                    "cloudwatch.namespace", namespace,
                    "cloudwatch.step", Duration.ofSeconds(stepSeconds).toString()
            );

            @Override
            public String get(String key) {
                return configuration.get(key);
            }

            @Override
            public boolean enabled() {
                return enabled;
            }
        };

        CloudWatchMeterRegistry registry = new CloudWatchMeterRegistry(
                cloudWatchConfig,
                Clock.SYSTEM,
                cloudWatchAsyncClient
        );

        // Add common tags
        registry.config().commonTags("service", applicationName);

        return registry;
    }
}

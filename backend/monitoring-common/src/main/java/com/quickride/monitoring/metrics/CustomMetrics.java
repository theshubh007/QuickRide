package com.quickride.monitoring.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Custom metrics for QuickRide platform
 */
@Component
@RequiredArgsConstructor
public class CustomMetrics {

    private final MeterRegistry meterRegistry;

    // Request metrics
    public void recordRequest(String endpoint, String method, int statusCode, long durationMs) {
        Timer.builder("http.server.requests")
                .tag("uri", endpoint)
                .tag("method", method)
                .tag("status", String.valueOf(statusCode))
                .register(meterRegistry)
                .record(durationMs, TimeUnit.MILLISECONDS);
    }

    public void incrementErrorCount(String errorType) {
        Counter.builder("application.errors")
                .tag("type", errorType)
                .register(meterRegistry)
                .increment();
    }

    // Ride metrics
    public void recordActiveRides(int count) {
        meterRegistry.gauge("rides.active", count);
    }

    public void incrementRideCreated() {
        Counter.builder("rides.created")
                .register(meterRegistry)
                .increment();
    }

    public void incrementRideCompleted() {
        Counter.builder("rides.completed")
                .register(meterRegistry)
                .increment();
    }

    public void incrementRideCancelled() {
        Counter.builder("rides.cancelled")
                .register(meterRegistry)
                .increment();
    }

    public void recordRideDuration(long durationSeconds) {
        Timer.builder("rides.duration")
                .register(meterRegistry)
                .record(Duration.ofSeconds(durationSeconds));
    }

    // Driver metrics
    public void recordAvailableDrivers(int count) {
        meterRegistry.gauge("drivers.available", count);
    }

    public void recordBusyDrivers(int count) {
        meterRegistry.gauge("drivers.busy", count);
    }

    public void recordDriverMatchTime(long durationMs) {
        Timer.builder("drivers.match.time")
                .register(meterRegistry)
                .record(durationMs, TimeUnit.MILLISECONDS);
    }

    // Kafka metrics
    public void recordKafkaLag(String topic, String consumerGroup, long lag) {
        meterRegistry.gauge("kafka.consumer.lag",
                java.util.List.of(
                        io.micrometer.core.instrument.Tag.of("topic", topic),
                        io.micrometer.core.instrument.Tag.of("group", consumerGroup)
                ),
                lag);
    }

    public void incrementKafkaMessagePublished(String topic) {
        Counter.builder("kafka.messages.published")
                .tag("topic", topic)
                .register(meterRegistry)
                .increment();
    }

    public void incrementKafkaMessageConsumed(String topic) {
        Counter.builder("kafka.messages.consumed")
                .tag("topic", topic)
                .register(meterRegistry)
                .increment();
    }

    public void incrementKafkaError(String topic, String errorType) {
        Counter.builder("kafka.errors")
                .tag("topic", topic)
                .tag("type", errorType)
                .register(meterRegistry)
                .increment();
    }

    // Redis metrics
    public void recordRedisCacheHit(String cacheName) {
        Counter.builder("redis.cache.hits")
                .tag("cache", cacheName)
                .register(meterRegistry)
                .increment();
    }

    public void recordRedisCacheMiss(String cacheName) {
        Counter.builder("redis.cache.misses")
                .tag("cache", cacheName)
                .register(meterRegistry)
                .increment();
    }

    public void recordRedisOperationTime(String operation, long durationMs) {
        Timer.builder("redis.operation.time")
                .tag("operation", operation)
                .register(meterRegistry)
                .record(durationMs, TimeUnit.MILLISECONDS);
    }

    // Database metrics
    public void recordDatabaseQueryTime(String queryType, long durationMs) {
        Timer.builder("database.query.time")
                .tag("type", queryType)
                .register(meterRegistry)
                .record(durationMs, TimeUnit.MILLISECONDS);
    }

    public void incrementDatabaseError(String errorType) {
        Counter.builder("database.errors")
                .tag("type", errorType)
                .register(meterRegistry)
                .increment();
    }
}

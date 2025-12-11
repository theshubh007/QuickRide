package com.quickride.monitoring.kafka;

import com.quickride.monitoring.tracing.TraceContextPropagator;
import org.apache.kafka.clients.consumer.ConsumerInterceptor;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.Headers;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Kafka consumer interceptor to extract and inject trace context
 */
public class TracingKafkaConsumerInterceptor<K, V> implements ConsumerInterceptor<K, V> {

    private TraceContextPropagator traceContextPropagator;

    @Override
    public ConsumerRecords<K, V> onConsume(ConsumerRecords<K, V> records) {
        if (traceContextPropagator == null) {
            traceContextPropagator = new TraceContextPropagator();
        }

        // Extract trace context from first record (if available)
        records.forEach(record -> {
            Headers headers = record.headers();
            Map<String, String> traceContext = new HashMap<>();

            for (Header header : headers) {
                String key = header.key();
                String value = new String(header.value(), StandardCharsets.UTF_8);
                traceContext.put(key, value);
            }

            // Inject trace context into current thread
            if (!traceContext.isEmpty()) {
                traceContextPropagator.injectTraceContext(traceContext);
            }
        });

        return records;
    }

    @Override
    public void onCommit(Map<TopicPartition, OffsetAndMetadata> offsets) {
        // No action needed
    }

    @Override
    public void close() {
        if (traceContextPropagator != null) {
            traceContextPropagator.clearTraceContext();
        }
    }

    @Override
    public void configure(Map<String, ?> configs) {
        // No configuration needed
    }
}

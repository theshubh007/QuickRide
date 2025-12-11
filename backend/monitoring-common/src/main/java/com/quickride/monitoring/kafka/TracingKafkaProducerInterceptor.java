package com.quickride.monitoring.kafka;

import com.quickride.monitoring.tracing.TraceContextPropagator;
import org.apache.kafka.clients.producer.ProducerInterceptor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.header.Headers;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Kafka producer interceptor to propagate trace context
 */
public class TracingKafkaProducerInterceptor<K, V> implements ProducerInterceptor<K, V> {

    private TraceContextPropagator traceContextPropagator;

    @Override
    public ProducerRecord<K, V> onSend(ProducerRecord<K, V> record) {
        if (traceContextPropagator == null) {
            traceContextPropagator = new TraceContextPropagator();
        }

        // Extract trace context
        Map<String, String> traceContext = traceContextPropagator.extractTraceContext();

        // Add trace context to Kafka headers
        Headers headers = record.headers();
        for (Map.Entry<String, String> entry : traceContext.entrySet()) {
            headers.add(entry.getKey(), entry.getValue().getBytes(StandardCharsets.UTF_8));
        }

        return new ProducerRecord<>(
                record.topic(),
                record.partition(),
                record.timestamp(),
                record.key(),
                record.value(),
                headers
        );
    }

    @Override
    public void onAcknowledgement(RecordMetadata metadata, Exception exception) {
        // No action needed
    }

    @Override
    public void close() {
        // No cleanup needed
    }

    @Override
    public void configure(Map<String, ?> configs) {
        // No configuration needed
    }
}

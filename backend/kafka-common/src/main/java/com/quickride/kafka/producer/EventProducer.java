package com.quickride.kafka.producer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Base Kafka event producer with error handling and retry logic.
 * Provides async publishing with callback handling for success/failure.
 */
@Component
public class EventProducer {

    private static final Logger logger = LoggerFactory.getLogger(EventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public EventProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * Publishes an event to the specified Kafka topic asynchronously.
     *
     * @param topic The Kafka topic name
     * @param key The message key (used for partitioning)
     * @param event The event object to publish
     * @return CompletableFuture with the send result
     */
    public CompletableFuture<SendResult<String, Object>> publishEvent(String topic, String key, Object event) {
        logger.debug("Publishing event to topic: {}, key: {}, event: {}", topic, key, event.getClass().getSimpleName());

        CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(topic, key, event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                logger.info("Event published successfully to topic: {}, partition: {}, offset: {}",
                        topic,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            } else {
                logger.error("Failed to publish event to topic: {}, key: {}, error: {}",
                        topic, key, ex.getMessage(), ex);
            }
        });

        return future;
    }

    /**
     * Publishes an event without a key (round-robin partitioning).
     *
     * @param topic The Kafka topic name
     * @param event The event object to publish
     * @return CompletableFuture with the send result
     */
    public CompletableFuture<SendResult<String, Object>> publishEvent(String topic, Object event) {
        return publishEvent(topic, null, event);
    }

    /**
     * Publishes an event synchronously with blocking wait.
     * Use sparingly as it blocks the calling thread.
     *
     * @param topic The Kafka topic name
     * @param key The message key
     * @param event The event object to publish
     * @throws RuntimeException if publishing fails
     */
    public void publishEventSync(String topic, String key, Object event) {
        try {
            SendResult<String, Object> result = publishEvent(topic, key, event).get();
            logger.info("Event published synchronously to topic: {}, partition: {}, offset: {}",
                    topic,
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset());
        } catch (Exception e) {
            logger.error("Failed to publish event synchronously to topic: {}, error: {}", topic, e.getMessage(), e);
            throw new RuntimeException("Failed to publish event to Kafka", e);
        }
    }
}

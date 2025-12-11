package com.quickride.kafka.consumer;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.util.backoff.ExponentialBackOff;
import org.springframework.kafka.listener.DefaultErrorHandler;

/**
 * Custom error handler for Kafka consumers with exponential backoff retry.
 */
public class KafkaErrorHandler extends DefaultErrorHandler {

    private static final Logger logger = LoggerFactory.getLogger(KafkaErrorHandler.class);

    public KafkaErrorHandler() {
        super(createBackOff());
    }

    private static ExponentialBackOff createBackOff() {
        ExponentialBackOff backOff = new ExponentialBackOff();
        backOff.setInitialInterval(100L); // Start with 100ms
        backOff.setMultiplier(2.0); // Double each time
        backOff.setMaxInterval(10000L); // Max 10 seconds
        backOff.setMaxElapsedTime(60000L); // Give up after 1 minute
        return backOff;
    }

    @Override
    public void handleRemaining(Exception thrownException, 
                                 java.util.List<ConsumerRecord<?, ?>> records,
                                 Consumer<?, ?> consumer, 
                                 MessageListenerContainer container) {
        
        records.forEach(record -> {
            logger.error("Failed to process message after retries. Topic: {}, Partition: {}, Offset: {}, Key: {}, Error: {}",
                    record.topic(),
                    record.partition(),
                    record.offset(),
                    record.key(),
                    thrownException.getMessage(),
                    thrownException);
        });

        // Call parent to handle DLT (Dead Letter Topic) if configured
        super.handleRemaining(thrownException, records, consumer, container);
    }
}

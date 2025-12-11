package com.quickride.kafka.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.support.Acknowledgment;

/**
 * Abstract base class for Kafka event consumers.
 * Provides common logging and acknowledgment handling.
 */
public abstract class BaseEventConsumer {

    protected final Logger logger = LoggerFactory.getLogger(getClass());

    /**
     * Process the event and acknowledge if successful.
     *
     * @param event The event to process
     * @param acknowledgment Kafka acknowledgment for manual commit
     */
    protected void processAndAcknowledge(Object event, Acknowledgment acknowledgment) {
        try {
            logger.debug("Processing event: {}", event.getClass().getSimpleName());
            processEvent(event);
            
            if (acknowledgment != null) {
                acknowledgment.acknowledge();
                logger.debug("Event processed and acknowledged successfully");
            }
        } catch (Exception e) {
            logger.error("Error processing event: {}, error: {}", 
                    event.getClass().getSimpleName(), e.getMessage(), e);
            throw new RuntimeException("Failed to process event", e);
        }
    }

    /**
     * Process the event. Implement this method in subclasses.
     *
     * @param event The event to process
     */
    protected abstract void processEvent(Object event);
}

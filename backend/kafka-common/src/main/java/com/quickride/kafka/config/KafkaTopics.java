package com.quickride.kafka.config;

/**
 * Kafka topic name constants for the QuickRide platform.
 * Centralized topic definitions to ensure consistency across all services.
 */
public final class KafkaTopics {
    
    // Ride lifecycle events
    public static final String RIDE_EVENTS = "ride-events";
    
    // Real-time driver location updates
    public static final String LOCATION_UPDATES = "location-updates";
    
    // User notifications (push notifications, SMS, email)
    public static final String NOTIFICATIONS = "notifications";
    
    private KafkaTopics() {
        // Prevent instantiation
    }
}

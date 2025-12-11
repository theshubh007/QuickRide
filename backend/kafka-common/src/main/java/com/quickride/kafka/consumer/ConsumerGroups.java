package com.quickride.kafka.consumer;

/**
 * Kafka consumer group IDs for QuickRide microservices.
 * Each service has its own consumer group to ensure independent message processing.
 */
public final class ConsumerGroups {

    // Ride Service consumer groups
    public static final String RIDE_SERVICE_GROUP = "ride-service-group";
    
    // Matching Service consumer groups
    public static final String MATCHING_SERVICE_GROUP = "matching-service-group";
    
    // User Service consumer groups
    public static final String USER_SERVICE_GROUP = "user-service-group";
    
    // Notification Service consumer groups
    public static final String NOTIFICATION_SERVICE_GROUP = "notification-service-group";
    
    // Analytics Service consumer groups (for future use)
    public static final String ANALYTICS_SERVICE_GROUP = "analytics-service-group";

    private ConsumerGroups() {
        // Prevent instantiation
    }
}

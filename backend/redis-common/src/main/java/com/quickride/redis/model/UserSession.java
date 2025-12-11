package com.quickride.redis.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Represents a user session stored in Redis cache.
 * Used for JWT token validation and session management.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSession implements Serializable {
    
    private String userId;
    private String email;
    private String role; // RIDER, DRIVER, ADMIN
    private String token;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private String deviceId;
    private String ipAddress;
}

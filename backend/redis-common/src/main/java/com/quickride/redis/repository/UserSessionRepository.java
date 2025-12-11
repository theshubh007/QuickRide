package com.quickride.redis.repository;

import com.quickride.redis.model.UserSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Repository for managing user sessions in Redis.
 * Supports JWT token validation and session management.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class UserSessionRepository {

    private static final String SESSION_KEY_PREFIX = "session:";
    private static final String USER_SESSIONS_KEY_PREFIX = "user:sessions:";
    private static final String TOKEN_BLACKLIST_KEY_PREFIX = "blacklist:token:";
    private static final long SESSION_TTL_HOURS = 24;
    private static final long TOKEN_BLACKLIST_TTL_HOURS = 48;

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * Save user session with automatic expiration based on token expiry.
     */
    public void saveSession(UserSession session) {
        try {
            String sessionKey = SESSION_KEY_PREFIX + session.getToken();
            String userSessionsKey = USER_SESSIONS_KEY_PREFIX + session.getUserId();
            
            // Calculate TTL based on session expiry
            long ttlSeconds = Duration.between(LocalDateTime.now(), 
                session.getExpiresAt()).getSeconds();
            
            if (ttlSeconds > 0) {
                // Store session data
                redisTemplate.opsForValue().set(sessionKey, session, 
                    ttlSeconds, TimeUnit.SECONDS);
                
                // Add to user's session set
                redisTemplate.opsForSet().add(userSessionsKey, session.getToken());
                redisTemplate.expire(userSessionsKey, SESSION_TTL_HOURS, TimeUnit.HOURS);
                
                log.debug("Saved session for userId: {}", session.getUserId());
            }
        } catch (Exception e) {
            log.error("Error saving session for userId: {}", session.getUserId(), e);
            throw new RuntimeException("Failed to save session", e);
        }
    }

    /**
     * Get session by token.
     */
    public UserSession getSession(String token) {
        try {
            String sessionKey = SESSION_KEY_PREFIX + token;
            Object result = redisTemplate.opsForValue().get(sessionKey);
            return result != null ? (UserSession) result : null;
        } catch (Exception e) {
            log.error("Error getting session for token", e);
            return null;
        }
    }

    /**
     * Validate if session exists and is not blacklisted.
     */
    public boolean isSessionValid(String token) {
        try {
            // Check if token is blacklisted
            if (isTokenBlacklisted(token)) {
                return false;
            }
            
            // Check if session exists
            UserSession session = getSession(token);
            return session != null && session.getExpiresAt().isAfter(LocalDateTime.now());
        } catch (Exception e) {
            log.error("Error validating session", e);
            return false;
        }
    }

    /**
     * Invalidate session (logout).
     * Removes session and adds token to blacklist.
     */
    public void invalidateSession(String token) {
        try {
            UserSession session = getSession(token);
            if (session != null) {
                String sessionKey = SESSION_KEY_PREFIX + token;
                String userSessionsKey = USER_SESSIONS_KEY_PREFIX + session.getUserId();
                
                // Remove session
                redisTemplate.delete(sessionKey);
                
                // Remove from user's session set
                redisTemplate.opsForSet().remove(userSessionsKey, token);
                
                // Add to blacklist
                blacklistToken(token);
                
                log.debug("Invalidated session for userId: {}", session.getUserId());
            }
        } catch (Exception e) {
            log.error("Error invalidating session", e);
        }
    }

    /**
     * Invalidate all sessions for a user.
     */
    public void invalidateAllUserSessions(String userId) {
        try {
            String userSessionsKey = USER_SESSIONS_KEY_PREFIX + userId;
            Set<Object> tokens = redisTemplate.opsForSet().members(userSessionsKey);
            
            if (tokens != null) {
                for (Object token : tokens) {
                    invalidateSession((String) token);
                }
            }
            
            log.debug("Invalidated all sessions for userId: {}", userId);
        } catch (Exception e) {
            log.error("Error invalidating all sessions for userId: {}", userId, e);
        }
    }

    /**
     * Add token to blacklist (for logout).
     */
    public void blacklistToken(String token) {
        try {
            String blacklistKey = TOKEN_BLACKLIST_KEY_PREFIX + token;
            redisTemplate.opsForValue().set(blacklistKey, true, 
                TOKEN_BLACKLIST_TTL_HOURS, TimeUnit.HOURS);
            
            log.debug("Blacklisted token");
        } catch (Exception e) {
            log.error("Error blacklisting token", e);
        }
    }

    /**
     * Check if token is blacklisted.
     */
    public boolean isTokenBlacklisted(String token) {
        try {
            String blacklistKey = TOKEN_BLACKLIST_KEY_PREFIX + token;
            Boolean result = (Boolean) redisTemplate.opsForValue().get(blacklistKey);
            return result != null && result;
        } catch (Exception e) {
            log.error("Error checking token blacklist", e);
            return false;
        }
    }

    /**
     * Get count of active sessions for a user.
     */
    public long getUserSessionCount(String userId) {
        try {
            String userSessionsKey = USER_SESSIONS_KEY_PREFIX + userId;
            Long count = redisTemplate.opsForSet().size(userSessionsKey);
            return count != null ? count : 0;
        } catch (Exception e) {
            log.error("Error getting session count for userId: {}", userId, e);
            return 0;
        }
    }

    /**
     * Extend session expiration.
     */
    public void extendSession(String token, long additionalHours) {
        try {
            String sessionKey = SESSION_KEY_PREFIX + token;
            redisTemplate.expire(sessionKey, additionalHours, TimeUnit.HOURS);
            log.debug("Extended session expiration");
        } catch (Exception e) {
            log.error("Error extending session", e);
        }
    }
}

package com.quickride.monitoring.aspect;

import com.quickride.monitoring.metrics.CustomMetrics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * Aspect to capture Redis cache metrics
 */
@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class RedisMetricsAspect {

    private final CustomMetrics customMetrics;

    @Around("execution(* org.springframework.data.redis.core.RedisTemplate.opsFor*(..).*(..))")
    public Object recordRedisOperation(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        String operation = joinPoint.getSignature().getName();
        
        try {
            Object result = joinPoint.proceed();
            long duration = System.currentTimeMillis() - startTime;
            
            customMetrics.recordRedisOperationTime(operation, duration);
            
            // Track cache hits/misses for get operations
            if (operation.contains("get") || operation.contains("Get")) {
                if (result != null) {
                    customMetrics.recordRedisCacheHit("default");
                } else {
                    customMetrics.recordRedisCacheMiss("default");
                }
            }
            
            return result;
        } catch (Exception e) {
            customMetrics.incrementErrorCount("redis_error");
            throw e;
        }
    }
}

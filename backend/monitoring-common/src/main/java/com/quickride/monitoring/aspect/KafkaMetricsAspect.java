package com.quickride.monitoring.aspect;

import com.quickride.monitoring.metrics.CustomMetrics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * Aspect to capture Kafka metrics
 */
@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaMetricsAspect {

    private final CustomMetrics customMetrics;

    @Around("@annotation(com.quickride.monitoring.annotation.KafkaPublish)")
    public Object recordKafkaPublish(ProceedingJoinPoint joinPoint) throws Throwable {
        String topic = extractTopicFromArgs(joinPoint.getArgs());
        
        try {
            Object result = joinPoint.proceed();
            customMetrics.incrementKafkaMessagePublished(topic);
            return result;
        } catch (Exception e) {
            customMetrics.incrementKafkaError(topic, "publish_error");
            throw e;
        }
    }

    @Around("@annotation(com.quickride.monitoring.annotation.KafkaConsume)")
    public Object recordKafkaConsume(ProceedingJoinPoint joinPoint) throws Throwable {
        String topic = extractTopicFromAnnotation(joinPoint);
        
        try {
            Object result = joinPoint.proceed();
            customMetrics.incrementKafkaMessageConsumed(topic);
            return result;
        } catch (Exception e) {
            customMetrics.incrementKafkaError(topic, "consume_error");
            throw e;
        }
    }

    private String extractTopicFromArgs(Object[] args) {
        // Simple extraction - can be enhanced based on actual implementation
        for (Object arg : args) {
            if (arg instanceof String && ((String) arg).contains("-")) {
                return (String) arg;
            }
        }
        return "unknown";
    }

    private String extractTopicFromAnnotation(ProceedingJoinPoint joinPoint) {
        // Extract from method signature or annotation
        return "unknown";
    }
}

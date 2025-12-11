package com.quickride.monitoring.aspect;

import com.amazonaws.xray.AWSXRay;
import com.amazonaws.xray.entities.Subsegment;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * Aspect to add X-Ray tracing to service methods
 */
@Aspect
@Component
@Slf4j
public class XRayTracingAspect {

    @Around("@within(org.springframework.stereotype.Service) && execution(public * *(..))")
    public Object traceServiceMethod(ProceedingJoinPoint joinPoint) throws Throwable {
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        String subsegmentName = className + "." + methodName;

        Subsegment subsegment = null;
        try {
            subsegment = AWSXRay.beginSubsegment(subsegmentName);
            
            // Add metadata
            if (subsegment != null) {
                subsegment.putMetadata("class", className);
                subsegment.putMetadata("method", methodName);
            }

            Object result = joinPoint.proceed();
            
            return result;
        } catch (Exception e) {
            if (subsegment != null) {
                subsegment.addException(e);
            }
            throw e;
        } finally {
            if (subsegment != null) {
                AWSXRay.endSubsegment();
            }
        }
    }

    @Around("@within(org.springframework.stereotype.Repository) && execution(public * *(..))")
    public Object traceRepositoryMethod(ProceedingJoinPoint joinPoint) throws Throwable {
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        String subsegmentName = "Database." + className + "." + methodName;

        Subsegment subsegment = null;
        try {
            subsegment = AWSXRay.beginSubsegment(subsegmentName);
            
            if (subsegment != null) {
                subsegment.setNamespace("remote");
                subsegment.putMetadata("repository", className);
                subsegment.putMetadata("operation", methodName);
            }

            Object result = joinPoint.proceed();
            
            return result;
        } catch (Exception e) {
            if (subsegment != null) {
                subsegment.addException(e);
            }
            throw e;
        } finally {
            if (subsegment != null) {
                AWSXRay.endSubsegment();
            }
        }
    }
}

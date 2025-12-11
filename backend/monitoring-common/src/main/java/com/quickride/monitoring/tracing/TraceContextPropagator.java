package com.quickride.monitoring.tracing;

import com.amazonaws.xray.AWSXRay;
import com.amazonaws.xray.entities.Segment;
import com.amazonaws.xray.entities.TraceHeader;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Utility to propagate trace context through Kafka events and HTTP calls
 */
@Component
public class TraceContextPropagator {

    public static final String TRACE_ID_KEY = "traceId";
    public static final String PARENT_ID_KEY = "parentId";
    public static final String CORRELATION_ID_KEY = "correlationId";

    /**
     * Extract current trace context for propagation
     */
    public Map<String, String> extractTraceContext() {
        Map<String, String> context = new HashMap<>();

        // Get X-Ray trace context
        try {
            Segment segment = AWSXRay.getCurrentSegment();
            if (segment != null) {
                TraceHeader traceHeader = new TraceHeader(
                        segment.getTraceId(),
                        segment.getId(),
                        segment.isSampled() ? TraceHeader.SampleDecision.SAMPLED : TraceHeader.SampleDecision.NOT_SAMPLED
                );
                context.put("X-Amzn-Trace-Id", traceHeader.toString());
                context.put(TRACE_ID_KEY, segment.getTraceId().toString());
                context.put(PARENT_ID_KEY, segment.getId());
            }
        } catch (Exception e) {
            // X-Ray not available or segment not found
        }

        // Get correlation ID from MDC
        String correlationId = MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
        if (correlationId != null) {
            context.put(CORRELATION_ID_KEY, correlationId);
        }

        return context;
    }

    /**
     * Inject trace context into current thread
     */
    public void injectTraceContext(Map<String, String> context) {
        if (context == null || context.isEmpty()) {
            return;
        }

        // Set correlation ID in MDC
        String correlationId = context.get(CORRELATION_ID_KEY);
        if (correlationId != null) {
            MDC.put(CorrelationIdFilter.CORRELATION_ID_MDC_KEY, correlationId);
        }

        // X-Ray trace context is automatically handled by the SDK
        // when the X-Amzn-Trace-Id header is present
    }

    /**
     * Clear trace context from current thread
     */
    public void clearTraceContext() {
        MDC.remove(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
    }
}

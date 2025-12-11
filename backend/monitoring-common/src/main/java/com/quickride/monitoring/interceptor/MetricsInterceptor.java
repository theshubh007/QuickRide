package com.quickride.monitoring.interceptor;

import com.quickride.monitoring.metrics.CustomMetrics;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Interceptor to capture HTTP request metrics
 */
@Component
@RequiredArgsConstructor
public class MetricsInterceptor implements HandlerInterceptor {

    private final CustomMetrics customMetrics;
    private static final String START_TIME_ATTRIBUTE = "startTime";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_TIME_ATTRIBUTE, System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, 
                                Object handler, Exception ex) {
        Long startTime = (Long) request.getAttribute(START_TIME_ATTRIBUTE);
        if (startTime != null) {
            long duration = System.currentTimeMillis() - startTime;
            String endpoint = request.getRequestURI();
            String method = request.getMethod();
            int statusCode = response.getStatus();

            customMetrics.recordRequest(endpoint, method, statusCode, duration);

            // Record errors
            if (statusCode >= 400) {
                String errorType = statusCode >= 500 ? "server_error" : "client_error";
                customMetrics.incrementErrorCount(errorType);
            }
        }
    }
}

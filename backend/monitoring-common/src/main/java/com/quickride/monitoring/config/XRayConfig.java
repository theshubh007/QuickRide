package com.quickride.monitoring.config;

import com.amazonaws.xray.AWSXRay;
import com.amazonaws.xray.AWSXRayRecorderBuilder;
import com.amazonaws.xray.jakarta.servlet.AWSXRayServletFilter;
import com.amazonaws.xray.plugins.EC2Plugin;
import com.amazonaws.xray.plugins.ECSPlugin;
import com.amazonaws.xray.strategy.sampling.LocalizedSamplingStrategy;
import jakarta.servlet.Filter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URL;

/**
 * AWS X-Ray configuration for distributed tracing
 */
@Configuration
public class XRayConfig {

    @Value("${spring.application.name}")
    private String serviceName;

    @Value("${xray.enabled:true}")
    private boolean xrayEnabled;

    @Bean
    public Filter tracingFilter() {
        if (!xrayEnabled) {
            return (request, response, chain) -> chain.doFilter(request, response);
        }

        // Configure X-Ray recorder
        AWSXRayRecorderBuilder builder = AWSXRayRecorderBuilder.standard()
                .withPlugin(new EC2Plugin())
                .withPlugin(new ECSPlugin());

        // Load sampling rules
        URL samplingRules = getClass().getClassLoader().getResource("xray-sampling-rules.json");
        if (samplingRules != null) {
            builder.withSamplingStrategy(new LocalizedSamplingStrategy(samplingRules));
        }

        AWSXRay.setGlobalRecorder(builder.build());

        // Return servlet filter
        return new AWSXRayServletFilter(serviceName);
    }
}

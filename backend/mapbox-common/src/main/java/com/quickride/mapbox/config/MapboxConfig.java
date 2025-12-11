package com.quickride.mapbox.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
@ConfigurationProperties(prefix = "mapbox.api")
@Data
public class MapboxConfig {
    
    private String key;
    private String baseUrl;
    private String geocodingUrl;
    private String directionsUrl;
    private int timeout;
    private RetryConfig retry;
    
    @Data
    public static class RetryConfig {
        private int maxAttempts;
        private long delay;
    }
    
    @Bean
    public RestTemplate mapboxRestTemplate() {
        return new RestTemplate();
    }
}

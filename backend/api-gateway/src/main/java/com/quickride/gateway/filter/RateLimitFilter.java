package com.quickride.gateway.filter;

import com.quickride.gateway.exception.GatewayException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Slf4j
@Component
public class RateLimitFilter extends AbstractGatewayFilterFactory<RateLimitFilter.Config> {

    private final ReactiveStringRedisTemplate redisTemplate;

    public RateLimitFilter(ReactiveStringRedisTemplate redisTemplate) {
        super(Config.class);
        this.redisTemplate = redisTemplate;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
            String clientIp = getClientIp(exchange);

            // Check user rate limit (100 req/min)
            if (userId != null) {
                return checkRateLimit("user:" + userId, 100, exchange)
                        .flatMap(allowed -> {
                            if (!allowed) {
                                log.warn("Rate limit exceeded for user: {}", userId);
                                return Mono.error(GatewayException.tooManyRequests("Rate limit exceeded for user"));
                            }
                            // Check IP rate limit (1000 req/min)
                            return checkRateLimit("ip:" + clientIp, 1000, exchange)
                                    .flatMap(ipAllowed -> {
                                        if (!ipAllowed) {
                                            log.warn("Rate limit exceeded for IP: {}", clientIp);
                                            return Mono.error(GatewayException.tooManyRequests("Rate limit exceeded for IP"));
                                        }
                                        return chain.filter(exchange);
                                    });
                        });
            } else {
                // For unauthenticated requests, only check IP rate limit
                return checkRateLimit("ip:" + clientIp, 1000, exchange)
                        .flatMap(allowed -> {
                            if (!allowed) {
                                log.warn("Rate limit exceeded for IP: {}", clientIp);
                                return Mono.error(GatewayException.tooManyRequests("Rate limit exceeded for IP"));
                            }
                            return chain.filter(exchange);
                        });
            }
        };
    }

    private Mono<Boolean> checkRateLimit(String key, int limit, ServerWebExchange exchange) {
        String rateLimitKey = "rate_limit:" + key;
        
        return redisTemplate.opsForValue()
                .increment(rateLimitKey)
                .flatMap(count -> {
                    if (count == 1) {
                        // Set expiration on first request
                        return redisTemplate.expire(rateLimitKey, Duration.ofMinutes(1))
                                .thenReturn(true);
                    }
                    return Mono.just(count <= limit);
                })
                .onErrorResume(e -> {
                    log.error("Redis error during rate limiting: {}", e.getMessage());
                    // Allow request if Redis is down
                    return Mono.just(true);
                });
    }

    private String getClientIp(ServerWebExchange exchange) {
        String xForwardedFor = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        
        if (exchange.getRequest().getRemoteAddress() != null) {
            return exchange.getRequest().getRemoteAddress().getAddress().getHostAddress();
        }
        
        return "unknown";
    }

    public static class Config {
        // Configuration properties if needed
    }
}

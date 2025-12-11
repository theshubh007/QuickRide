package com.quickride.gateway.filter;

import com.quickride.gateway.exception.GatewayException;
import com.quickride.gateway.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class JwtAuthenticationFilter extends AbstractGatewayFilterFactory<JwtAuthenticationFilter.Config> {
    
    private final JwtUtil jwtUtil;

    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        super(Config.class);
        this.jwtUtil = jwtUtil;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                log.warn("Missing or invalid Authorization header");
                return Mono.error(GatewayException.unauthorized("Missing or invalid Authorization header"));
            }

            String token = authHeader.substring(7);

            try {
                if (!jwtUtil.validateToken(token)) {
                    log.warn("Invalid or expired JWT token");
                    return Mono.error(GatewayException.unauthorized("Invalid or expired token"));
                }

                String userId = jwtUtil.extractUserId(token);
                String role = jwtUtil.extractRole(token);

                // Add user info to request headers for downstream services
                ServerWebExchange modifiedExchange = exchange.mutate()
                        .request(r -> r.header("X-User-Id", userId)
                                      .header("X-User-Role", role))
                        .build();

                log.debug("JWT validated for user: {} with role: {}", userId, role);
                return chain.filter(modifiedExchange);

            } catch (Exception e) {
                log.error("JWT validation error: {}", e.getMessage());
                return Mono.error(GatewayException.unauthorized("Token validation failed"));
            }
        };
    }

    public static class Config {
        // Configuration properties if needed
    }
}

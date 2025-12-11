package com.quickride.auth.filter;

import com.quickride.auth.service.AuthService;
import com.quickride.auth.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    
    private final JwtService jwtService;
    private final AuthService authService;
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, 
                                    HttpServletResponse response, 
                                    FilterChain filterChain) throws ServletException, IOException {
        
        String authHeader = request.getHeader("Authorization");
        
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            
            try {
                if (authService.validateToken(token)) {
                    String userId = jwtService.extractUserId(token);
                    request.setAttribute("userId", userId);
                    log.debug("Valid token for user: {}", userId);
                } else {
                    log.warn("Invalid or expired token");
                }
            } catch (Exception e) {
                log.error("Error validating token: {}", e.getMessage());
            }
        }
        
        filterChain.doFilter(request, response);
    }
}

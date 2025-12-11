package com.quickride.auth.service;

import com.quickride.auth.dto.AuthResponse;
import com.quickride.auth.dto.LoginRequest;
import com.quickride.auth.dto.RegisterRequest;
import com.quickride.auth.dto.TokenClaims;
import com.quickride.auth.exception.AuthenticationException;
import com.quickride.auth.exception.UserAlreadyExistsException;
import com.quickride.auth.model.Session;
import com.quickride.auth.model.User;
import com.quickride.auth.repository.SessionRepository;
import com.quickride.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
    
    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(12);
    
    @Value("${jwt.expiration}")
    private long expiration;
    
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering new user with email: {}", request.getEmail());
        
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("User with email " + request.getEmail() + " already exists");
        }
        
        String hashedPassword = passwordEncoder.encode(request.getPassword());
        
        User user = User.builder()
                .email(request.getEmail())
                .passwordHash(hashedPassword)
                .role(request.getRole())
                .build();
        
        user = userRepository.save(user);
        log.info("User registered successfully with ID: {}", user.getId());
        
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        
        createSession(user.getId(), accessToken);
        
        return AuthResponse.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .role(user.getRole())
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(expiration)
                .build();
    }
    
    @Transactional
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for email: {}", request.getEmail());
        
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new AuthenticationException("Invalid credentials"));
        
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new AuthenticationException("Invalid credentials");
        }
        
        log.info("User authenticated successfully: {}", user.getId());
        
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        
        createSession(user.getId(), accessToken);
        
        return AuthResponse.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .role(user.getRole())
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(expiration)
                .build();
    }
    
    @Transactional
    public void logout(String token) {
        log.info("Logout request received");
        
        if (!jwtService.validateToken(token)) {
            throw new AuthenticationException("Invalid token");
        }
        
        String userId = jwtService.extractUserId(token);
        TokenClaims claims = jwtService.extractClaims(token);
        
        long expirationTime = claims.getExpiration() - System.currentTimeMillis();
        if (expirationTime > 0) {
            tokenBlacklistService.blacklistToken(token, expirationTime);
        }
        
        log.info("User logged out successfully: {}", userId);
    }
    
    public boolean validateToken(String token) {
        if (tokenBlacklistService.isTokenBlacklisted(token)) {
            return false;
        }
        return jwtService.validateToken(token);
    }
    
    public TokenClaims extractClaims(String token) {
        if (tokenBlacklistService.isTokenBlacklisted(token)) {
            throw new AuthenticationException("Token has been invalidated");
        }
        return jwtService.extractClaims(token);
    }
    
    @Transactional
    public AuthResponse refreshToken(String refreshToken) {
        log.info("Refresh token request received");
        
        if (!jwtService.validateToken(refreshToken)) {
            throw new AuthenticationException("Invalid refresh token");
        }
        
        if (tokenBlacklistService.isTokenBlacklisted(refreshToken)) {
            throw new AuthenticationException("Refresh token has been invalidated");
        }
        
        String userId = jwtService.extractUserId(refreshToken);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthenticationException("User not found"));
        
        String newAccessToken = jwtService.generateAccessToken(user);
        String newRefreshToken = jwtService.generateRefreshToken(user);
        
        createSession(user.getId(), newAccessToken);
        
        log.info("Token refreshed successfully for user: {}", userId);
        
        return AuthResponse.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .role(user.getRole())
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .expiresIn(expiration)
                .build();
    }
    
    private void createSession(String userId, String token) {
        Session session = Session.builder()
                .userId(userId)
                .expiresAt(LocalDateTime.now().plusDays(1))
                .build();
        
        sessionRepository.save(session);
    }
}

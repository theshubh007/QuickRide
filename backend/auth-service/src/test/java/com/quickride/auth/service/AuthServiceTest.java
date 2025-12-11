package com.quickride.auth.service;

import com.quickride.auth.dto.LoginRequest;
import com.quickride.auth.dto.RegisterRequest;
import com.quickride.auth.entity.User;
import com.quickride.auth.exception.AuthException;
import com.quickride.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest validRegisterRequest;
    private LoginRequest validLoginRequest;
    private User testUser;

    @BeforeEach
    void setUp() {
        validRegisterRequest = RegisterRequest.builder()
                .email("test@example.com")
                .password("password123")
                .firstName("John")
                .lastName("Doe")
                .phoneNumber("+1234567890")
                .role("RIDER")
                .build();

        validLoginRequest = LoginRequest.builder()
                .email("test@example.com")
                .password("password123")
                .build();

        testUser = User.builder()
                .id("user-123")
                .email("test@example.com")
                .password("encoded-password")
                .firstName("John")
                .lastName("Doe")
                .phoneNumber("+1234567890")
                .role("RIDER")
                .isActive(true)
                .build();
    }

    @Test
    void register_WithValidInput_ShouldCreateUser() {
        // Given
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");

        // When
        var result = authService.register(validRegisterRequest);

        // Then
        assertNotNull(result);
        assertEquals("jwt-token", result.getAccessToken());
        assertEquals("RIDER", result.getRole());
        verify(userRepository).save(any(User.class));
        verify(passwordEncoder).encode("password123");
    }

    @Test
    void register_WithExistingEmail_ShouldThrowException() {
        // Given
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(testUser));

        // When & Then
        assertThrows(AuthException.class, () -> authService.register(validRegisterRequest));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_WithInvalidEmail_ShouldThrowException() {
        // Given
        validRegisterRequest.setEmail("invalid-email");

        // When & Then
        assertThrows(AuthException.class, () -> authService.register(validRegisterRequest));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_WithValidCredentials_ShouldReturnToken() {
        // Given
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");

        // When
        var result = authService.login(validLoginRequest);

        // Then
        assertNotNull(result);
        assertEquals("jwt-token", result.getAccessToken());
        assertEquals("RIDER", result.getRole());
    }

    @Test
    void login_WithInvalidEmail_ShouldThrowException() {
        // Given
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());

        // When & Then
        assertThrows(AuthException.class, () -> authService.login(validLoginRequest));
    }

    @Test
    void login_WithInvalidPassword_ShouldThrowException() {
        // Given
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        // When & Then
        assertThrows(AuthException.class, () -> authService.login(validLoginRequest));
    }

    @Test
    void login_WithInactiveUser_ShouldThrowException() {
        // Given
        testUser.setActive(false);
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

        // When & Then
        assertThrows(AuthException.class, () -> authService.login(validLoginRequest));
    }
}
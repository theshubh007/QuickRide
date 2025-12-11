package com.quickride.user.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickride.user.dto.UpdateUserProfileRequest;
import com.quickride.user.entity.User;
import com.quickride.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureWebMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureWebMvc
@ActiveProfiles("test")
@Transactional
class UserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id("user-123")
                .email("test@example.com")
                .firstName("John")
                .lastName("Doe")
                .phoneNumber("+1234567890")
                .profilePhotoUrl("https://example.com/photo.jpg")
                .isActive(true)
                .build();
        
        userRepository.save(testUser);
    }

    @Test
    void getUserProfile_WithValidUserId_ShouldReturnUserProfile() throws Exception {
        mockMvc.perform(get("/users/{userId}", testUser.getId())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testUser.getId()))
                .andExpect(jsonPath("$.email").value(testUser.getEmail()))
                .andExpect(jsonPath("$.firstName").value(testUser.getFirstName()))
                .andExpect(jsonPath("$.lastName").value(testUser.getLastName()));
    }

    @Test
    void getUserProfile_WithInvalidUserId_ShouldReturn404() throws Exception {
        mockMvc.perform(get("/users/{userId}", "non-existent-id")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateUserProfile_WithValidData_ShouldUpdateProfile() throws Exception {
        UpdateUserProfileRequest request = UpdateUserProfileRequest.builder()
                .firstName("Jane")
                .lastName("Smith")
                .phoneNumber("+9876543210")
                .build();

        mockMvc.perform(put("/users/{userId}", testUser.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Jane"))
                .andExpect(jsonPath("$.lastName").value("Smith"))
                .andExpect(jsonPath("$.phoneNumber").value("+9876543210"));
    }

    @Test
    void updateUserProfile_WithInvalidPhoneNumber_ShouldReturn400() throws Exception {
        UpdateUserProfileRequest request = UpdateUserProfileRequest.builder()
                .firstName("Jane")
                .lastName("Smith")
                .phoneNumber("invalid-phone")
                .build();

        mockMvc.perform(put("/users/{userId}", testUser.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getUserReviews_WithValidUserId_ShouldReturnReviews() throws Exception {
        mockMvc.perform(get("/users/{userId}/reviews", testUser.getId())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
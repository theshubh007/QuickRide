package com.quickride.user.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickride.user.dto.UpdateDriverAvailabilityRequest;
import com.quickride.user.dto.UpdateDriverProfileRequest;
import com.quickride.user.entity.DriverProfile;
import com.quickride.user.entity.User;
import com.quickride.user.repository.DriverProfileRepository;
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
class DriverControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DriverProfileRepository driverProfileRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private User testDriver;
    private DriverProfile testDriverProfile;

    @BeforeEach
    void setUp() {
        testDriver = User.builder()
                .id("driver-123")
                .email("driver@example.com")
                .firstName("John")
                .lastName("Driver")
                .phoneNumber("+1234567890")
                .isActive(true)
                .build();
        
        userRepository.save(testDriver);

        testDriverProfile = DriverProfile.builder()
                .id("driver-profile-123")
                .userId(testDriver.getId())
                .licenseNumber("DL123456789")
                .vehicleType("SEDAN")
                .vehicleMake("Toyota")
                .vehicleModel("Camry")
                .vehicleYear(2020)
                .vehiclePlateNumber("ABC123")
                .isAvailable(true)
                .rating(4.5)
                .totalRides(100)
                .acceptanceRate(0.95)
                .build();
        
        driverProfileRepository.save(testDriverProfile);
    }

    @Test
    void getDriverProfile_WithValidDriverId_ShouldReturnProfile() throws Exception {
        mockMvc.perform(get("/drivers/{driverId}", testDriver.getId())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(testDriver.getId()))
                .andExpect(jsonPath("$.licenseNumber").value("DL123456789"))
                .andExpect(jsonPath("$.vehicleType").value("SEDAN"))
                .andExpect(jsonPath("$.rating").value(4.5));
    }

    @Test
    void updateDriverProfile_WithValidData_ShouldUpdateProfile() throws Exception {
        UpdateDriverProfileRequest request = UpdateDriverProfileRequest.builder()
                .vehicleType("SUV")
                .vehicleMake("Honda")
                .vehicleModel("CR-V")
                .vehicleYear(2021)
                .vehiclePlateNumber("XYZ789")
                .build();

        mockMvc.perform(put("/drivers/{driverId}", testDriver.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleType").value("SUV"))
                .andExpect(jsonPath("$.vehicleMake").value("Honda"))
                .andExpect(jsonPath("$.vehicleModel").value("CR-V"));
    }

    @Test
    void updateDriverAvailability_ShouldToggleAvailability() throws Exception {
        UpdateDriverAvailabilityRequest request = UpdateDriverAvailabilityRequest.builder()
                .isAvailable(false)
                .build();

        mockMvc.perform(put("/drivers/availability")
                .header("X-User-Id", testDriver.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isAvailable").value(false));
    }

    @Test
    void updateDriverAvailability_WithoutUserId_ShouldReturn400() throws Exception {
        UpdateDriverAvailabilityRequest request = UpdateDriverAvailabilityRequest.builder()
                .isAvailable(false)
                .build();

        mockMvc.perform(put("/drivers/availability")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
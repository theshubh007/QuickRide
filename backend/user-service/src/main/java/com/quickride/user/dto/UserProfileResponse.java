package com.quickride.user.dto;

import com.quickride.user.model.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {
    private String id;
    private String email;
    private String name;
    private String phone;
    private UserRole role;
    private String photoUrl;
    private Double rating;
    private Integer totalRides;
    private LocalDateTime createdAt;
}

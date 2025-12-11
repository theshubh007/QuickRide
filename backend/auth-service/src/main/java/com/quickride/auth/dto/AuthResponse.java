package com.quickride.auth.dto;

import com.quickride.auth.model.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String userId;
    private String email;
    private UserRole role;
    private String accessToken;
    private String refreshToken;
    private long expiresIn;
}

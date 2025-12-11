package com.quickride.user.controller;

import com.quickride.user.dto.ReviewResponse;
import com.quickride.user.dto.UpdateUserProfileRequest;
import com.quickride.user.dto.UserProfileResponse;
import com.quickride.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/{userId}")
    public ResponseEntity<UserProfileResponse> getUserProfile(@PathVariable String userId) {
        log.info("GET /users/{} - Fetching user profile", userId);
        UserProfileResponse response = userService.getUserProfile(userId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{userId}")
    public ResponseEntity<UserProfileResponse> updateUserProfile(
            @PathVariable String userId,
            @Valid @RequestBody UpdateUserProfileRequest request) {
        log.info("PUT /users/{} - Updating user profile", userId);
        UserProfileResponse response = userService.updateUserProfile(userId, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{userId}/reviews")
    public ResponseEntity<List<ReviewResponse>> getUserReviews(@PathVariable String userId) {
        log.info("GET /users/{}/reviews - Fetching user reviews", userId);
        List<ReviewResponse> reviews = userService.getUserReviews(userId);
        return ResponseEntity.ok(reviews);
    }
}

package com.quickride.user.service;

import com.quickride.user.dto.ReviewResponse;
import com.quickride.user.dto.UpdateUserProfileRequest;
import com.quickride.user.dto.UserProfileResponse;
import com.quickride.user.exception.ResourceNotFoundException;
import com.quickride.user.model.Review;
import com.quickride.user.model.User;
import com.quickride.user.repository.ReviewRepository;
import com.quickride.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;

    public UserProfileResponse getUserProfile(String userId) {
        log.debug("Fetching user profile for userId: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        
        return mapToUserProfileResponse(user);
    }

    @Transactional
    public UserProfileResponse updateUserProfile(String userId, UpdateUserProfileRequest request) {
        log.debug("Updating user profile for userId: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (request.getName() != null) {
            user.setName(request.getName());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        if (request.getPhotoUrl() != null) {
            user.setPhotoUrl(request.getPhotoUrl());
        }

        User updatedUser = userRepository.save(user);
        log.info("User profile updated successfully for userId: {}", userId);
        
        return mapToUserProfileResponse(updatedUser);
    }

    public List<ReviewResponse> getUserReviews(String userId) {
        log.debug("Fetching reviews for userId: {}", userId);
        
        // Verify user exists
        userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        List<Review> reviews = reviewRepository.findByRevieweeIdOrderByCreatedAtDesc(userId);
        
        return reviews.stream()
                .map(this::mapToReviewResponse)
                .collect(Collectors.toList());
    }

    private UserProfileResponse mapToUserProfileResponse(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .phone(user.getPhone())
                .role(user.getRole())
                .photoUrl(user.getPhotoUrl())
                .rating(user.getRating())
                .totalRides(user.getTotalRides())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private ReviewResponse mapToReviewResponse(Review review) {
        User reviewer = userRepository.findById(review.getReviewerId()).orElse(null);
        
        return ReviewResponse.builder()
                .id(review.getId())
                .rideId(review.getRideId())
                .reviewerId(review.getReviewerId())
                .reviewerName(reviewer != null ? reviewer.getName() : "Unknown")
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .build();
    }
}

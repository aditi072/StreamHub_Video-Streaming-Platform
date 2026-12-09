package com.streamhub.user.dto;

import com.streamhub.user.entity.User;
import com.streamhub.user.enums.Role;
import lombok.Builder;

import java.time.LocalDateTime;

// Java 17+ Records with Builder Approach

@Builder
public record UserResponse(
        Long id,
        String username,
        String fullName,
        String email,
        Role role,
        boolean enabled,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
    )
{
    /** One place that turns the User entity into the JSON we send. Used by auth, profile and admin code. */
    public static UserResponse from(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .enabled(user.isEnabled())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}

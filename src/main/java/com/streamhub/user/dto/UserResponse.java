package com.streamhub.user.dto;

import com.streamhub.user.enums.Role;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

// Java 17+ Records with Builder Approach

@Builder
public record UserResponse(
        Long id,
        String username,
        String email,
        Role role,
        LocalDateTime createdAt
    )
{
}


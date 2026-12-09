package com.streamhub.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body for PUT /api/v1/users/me. Email, role and password are deliberately NOT here: users can't change those this way. */
public record UpdateProfileRequest(
        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 50)
        String username,

        @Size(max = 100, message = "Full name can be at most 100 characters")
        String fullName
) {
}

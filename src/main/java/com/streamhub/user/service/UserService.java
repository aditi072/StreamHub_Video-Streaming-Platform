package com.streamhub.user.service;

import com.streamhub.user.dto.UpdateProfileRequest;
import com.streamhub.user.dto.UserResponse;
import com.streamhub.user.entity.User;
import com.streamhub.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** The logged-in user's own profile. */
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;

    public UserResponse getByEmail(String email) {
        return UserResponse.from(findByEmail(email));
    }

    /**
     * Updates username and full name. @Transactional: we load the entity, change it,
     * and Hibernate writes the UPDATE when the method returns (no explicit save needed, but it's clearer).
     */
    @Transactional
    public UserResponse updateProfile(String email, UpdateProfileRequest request) {
        User user = findByEmail(email);

        String newUsername = request.username().trim();
        // Only check uniqueness if the username actually changes
        if (!newUsername.equals(user.getUsername()) && userRepository.existsByUsername(newUsername)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username already exists");
        }

        user.setUsername(newUsername);
        String fullName = request.fullName() == null ? null : request.fullName().trim();
        user.setFullName(fullName == null || fullName.isEmpty() ? null : fullName);

        return UserResponse.from(userRepository.save(user));
    }

    private User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}

package com.streamhub.user.service;

import com.streamhub.common.dto.PageResponse;
import com.streamhub.user.dto.UserResponse;
import com.streamhub.user.entity.User;
import com.streamhub.user.enums.Role;
import com.streamhub.user.event.UserDisabledEvent;
import com.streamhub.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

/** What an ADMIN can do to other users. The controller makes sure only admins get here. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserService {

    /** Only these fields may be used in ?sort=. Anything else would make Hibernate throw a 500. */
    private static final Set<String> SORTABLE_FIELDS =
            Set.of("id", "username", "fullName", "email", "role", "enabled", "createdAt");

    private final UserRepository userRepository;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(String search, Pageable pageable) {
//        Sort.Order represents one sorting instruction: which field to sort by and in which direction
        for (Sort.Order order : pageable.getSort()) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Cannot sort by '" + order.getProperty() + "'. Allowed: " + SORTABLE_FIELDS);
            }
        }

        Page<User> users = (search == null || search.isBlank())
                ? userRepository.findAll(pageable)
                : userRepository.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        search.trim(), search.trim(), pageable);

        // Page.map converts every User on this page into a UserResponse
        return PageResponse.from(users.map(UserResponse::from));
    }

    @Transactional
    public UserResponse changeRole(Long userId, Role newRole, String adminEmail) {
        User user = findById(userId);
        refuseIfSelf(user, adminEmail, "You cannot change your own role");

        log.info("Admin {} changed role of {} from {} to {}", adminEmail, user.getEmail(), user.getRole(), newRole);
        user.setRole(newRole);
        // No need to touch tokens: JwtAuthenticationFilter reads the role from the DB on every request,
        // so the new role applies from the user's very next request.
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse changeStatus(Long userId, boolean enabled, String adminEmail) {
        User user = findById(userId);
        refuseIfSelf(user, adminEmail, "You cannot disable your own account");

        log.info("Admin {} set enabled={} for {}", adminEmail, enabled, user.getEmail());
        user.setEnabled(enabled);
        User saved = userRepository.save(user);

        if (!enabled) {
            // Tell the auth module to revoke this user's refresh tokens (runs in this same transaction).
            events.publishEvent(new UserDisabledEvent(saved.getId()));
        }
        return UserResponse.from(saved);
    }

    private User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    /** Stops an admin from locking themselves out (and leaving the app with no admin). */
    private void refuseIfSelf(User target, String adminEmail, String message) {
        if (target.getEmail().equalsIgnoreCase(adminEmail)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }
}

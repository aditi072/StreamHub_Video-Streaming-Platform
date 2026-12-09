package com.streamhub.user.repository;

import com.streamhub.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByUsername(String username);

    /**
     * Admin search box. Spring Data builds the SQL from the method name:
     * WHERE lower(username) LIKE %?% OR lower(email) LIKE %?%  ... plus ORDER BY / LIMIT from the Pageable.
     */
    Page<User> findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String username, String email, Pageable pageable);
}

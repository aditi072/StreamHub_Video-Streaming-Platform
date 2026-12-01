package com.streamhub.auth.service;

import com.streamhub.auth.dto.AuthResponse;
import com.streamhub.auth.dto.LoginRequest;
import com.streamhub.auth.jwt.JwtService;
import com.streamhub.auth.dto.RegisterRequest;
import com.streamhub.user.dto.UserResponse;
import com.streamhub.user.entity.User;
import com.streamhub.user.enums.Role;
import com.streamhub.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public UserResponse register(RegisterRequest registerRequest) {
        String email =  registerRequest.getEmail();
        String password = registerRequest.getPassword();
        String username = registerRequest.getUsername();

        // Check if email already exists
        if(userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email already exists");
        }

        // Check if username already exists
        if(userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username already exists");
        }

        // Create User
        User user = new User();
        user.setUsername(registerRequest.getUsername());
        user.setEmail(email);

        // Assign default role
        user.setRole(Role.USER);

        // Encrypt password using Bcrypt
        user.setPassword(passwordEncoder.encode(password));

        // Save User in DB
        log.info("Processing registration for {}", user.getEmail());
        User savedUser = userRepository.save(user);

        // convert entity into response DTO
        return UserResponse.builder()
                .id(savedUser.getId())
                .username(savedUser.getUsername())
                .email(savedUser.getEmail())
                .role(savedUser.getRole())
                .createdAt(savedUser.getCreatedAt())
                .build();
    }

    public AuthResponse login(LoginRequest loginRequest) {
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(loginRequest.getEmail(), loginRequest.getPassword()));
        } catch (AuthenticationException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        log.info("Processing login for {}", loginRequest.getEmail());

        // 2. Credentials are correct: load our User entity and issue a token for it.
        User user = userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        String token = jwtService.generateToken(user);

        return AuthResponse.builder()
                .accessToken(token)
                .expiresInSeconds(jwtService.getExpirationSeconds())
                .build();
    }
}

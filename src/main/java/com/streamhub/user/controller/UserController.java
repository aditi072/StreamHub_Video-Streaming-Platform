package com.streamhub.user.controller;

import com.streamhub.user.dto.UserResponse;
import com.streamhub.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    /**
     * A protected endpoint: only works with a valid "Authorization: Bearer <token>" header.
     * @AuthenticationPrincipal hands us the email that JwtAuthenticationFilter put into the security context.
     */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal String email) {
        return ResponseEntity.ok(userService.getByEmail(email));
    }
}

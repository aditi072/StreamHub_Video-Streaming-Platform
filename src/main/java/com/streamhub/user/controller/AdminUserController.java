package com.streamhub.user.controller;

import com.streamhub.common.dto.PageResponse;
import com.streamhub.user.dto.UpdateRoleRequest;
import com.streamhub.user.dto.UpdateStatusRequest;
import com.streamhub.user.dto.UserResponse;
import com.streamhub.user.service.AdminUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * User management for admins.
 * @PreAuthorize on the class applies to every method: Spring checks the caller has ROLE_ADMIN
 * BEFORE the method runs, and answers 403 Forbidden otherwise.
 * (Needs @EnableMethodSecurity, which is on SecurityConfig.)
 */
@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    /**
     * GET /api/v1/admin/users?page=0&size=10&sort=createdAt,desc&search=ali
     * Spring builds the Pageable from page/size/sort; @PageableDefault is used when they're missing.
     */
    @GetMapping
    public ResponseEntity<PageResponse<UserResponse>> list(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(adminUserService.listUsers(search, pageable));
    }

    /** PATCH /api/v1/admin/users/5/role   body: {"role":"CREATOR"} */
    @PatchMapping("/{id}/role")
    public ResponseEntity<UserResponse> changeRole(@PathVariable Long id,
                                                   @Valid @RequestBody UpdateRoleRequest request,
                                                   @AuthenticationPrincipal String adminEmail) {
        return ResponseEntity.ok(adminUserService.changeRole(id, request.role(), adminEmail));
    }

    /** PATCH /api/v1/admin/users/5/status   body: {"enabled":false} */
    @PatchMapping("/{id}/status")
    public ResponseEntity<UserResponse> changeStatus(@PathVariable Long id,
                                                     @Valid @RequestBody UpdateStatusRequest request,
                                                     @AuthenticationPrincipal String adminEmail) {
        return ResponseEntity.ok(adminUserService.changeStatus(id, request.enabled(), adminEmail));
    }
}

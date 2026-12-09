package com.streamhub.user.dto;

import com.streamhub.user.enums.Role;
import jakarta.validation.constraints.NotNull;

/** Body for PATCH /api/v1/admin/users/{id}/role, e.g. {"role":"CREATOR"} */
public record UpdateRoleRequest(@NotNull(message = "Role is required") Role role) {
}

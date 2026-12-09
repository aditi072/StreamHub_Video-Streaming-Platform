package com.streamhub.user.dto;

import jakarta.validation.constraints.NotNull;

/** Body for PATCH /api/v1/admin/users/{id}/status, e.g. {"enabled":false} */
public record UpdateStatusRequest(@NotNull(message = "enabled is required") Boolean enabled) {
}

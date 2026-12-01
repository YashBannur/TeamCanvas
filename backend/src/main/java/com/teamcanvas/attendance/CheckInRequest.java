package com.teamcanvas.attendance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CheckInRequest(
        @NotBlank(message = "Time zone is required")
        @Size(max = 80, message = "Time zone must be at most 80 characters")
        String timeZone) {
}
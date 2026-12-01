package com.teamcanvas.attendance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CheckOutRequest(
        @NotBlank(message = "Please add a summary before checking out")
        @Size(max = 2000, message = "Summary must be at most 2000 characters")
        String summary) {
}
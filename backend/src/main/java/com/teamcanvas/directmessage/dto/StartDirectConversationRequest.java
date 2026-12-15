package com.teamcanvas.directmessage.dto;

import jakarta.validation.constraints.NotNull;

public record StartDirectConversationRequest(
        @NotNull Long otherUserId) {
}
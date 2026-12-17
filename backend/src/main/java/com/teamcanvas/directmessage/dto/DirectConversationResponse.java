package com.teamcanvas.directmessage.dto;

import java.time.Instant;

public record DirectConversationResponse(
        Long conversationId,
        Long otherUserId,
        String otherUserName,
        String otherUserEmail,
        Instant lastMessageAt,
        long unreadCount,
        boolean online) {
}

package com.teamcanvas.directmessage.dto;

public record DirectMessageContactResponse(
        Long userId,
        String name,
        String email,
        boolean online) {
    public DirectMessageContactResponse(Long userId, String name, String email) {
        this(userId, name, email, false);
    }
}

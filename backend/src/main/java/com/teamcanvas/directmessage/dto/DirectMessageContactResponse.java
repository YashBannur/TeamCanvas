package com.teamcanvas.directmessage.dto;

public record DirectMessageContactResponse(
        Long userId,
        String name,
        String email) {
}
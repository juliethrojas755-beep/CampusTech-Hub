package com.campustech.hub.dto;

import com.campustech.hub.model.Role;

import java.time.LocalDateTime;

// Nunca incluye la contraseña, ni siquiera el hash
public record UserResponse(
        Long id,
        String name,
        String email,
        Role role,
        boolean active,
        LocalDateTime createdAt
) {
}

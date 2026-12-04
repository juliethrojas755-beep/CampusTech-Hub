package com.campustech.hub.dto;

import com.campustech.hub.model.Role;

public record LoginResponse(
        String token,
        String type,
        String email,
        String name,
        Role role
) {
}

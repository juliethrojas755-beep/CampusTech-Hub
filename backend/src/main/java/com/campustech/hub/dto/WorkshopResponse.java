package com.campustech.hub.dto;

import com.campustech.hub.model.WorkshopStatus;

import java.time.LocalDateTime;

// availableSlots ya viene calculado para que el frontend no repita la resta
public record WorkshopResponse(
        Long id,
        String title,
        String description,
        String mentorName,
        String category,
        LocalDateTime dateTime,
        int maxCapacity,
        int occupiedSlots,
        int availableSlots,
        WorkshopStatus status
) {
}

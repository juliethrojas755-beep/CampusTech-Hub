package com.campustech.hub.dto;

import com.campustech.hub.model.Workshop;

// Clase final con constructor privado: solo agrupa conversiones, no se instancia ni se inyecta
public final class WorkshopMapper {

    private WorkshopMapper() {
    }

    // strip() y no trim(): también quita espacios Unicode que llegan al copiar y pegar desde otras páginas
    public static Workshop toEntity(WorkshopRequest request) {
        return new Workshop(
                request.title().strip(),
                request.description().strip(),
                request.mentorName().strip(),
                request.category().strip(),
                request.dateTime(),
                request.maxCapacity());
    }

    public static WorkshopResponse toResponse(Workshop workshop) {
        return new WorkshopResponse(
                workshop.getId(),
                workshop.getTitle(),
                workshop.getDescription(),
                workshop.getMentorName(),
                workshop.getCategory(),
                workshop.getDateTime(),
                workshop.getMaxCapacity(),
                workshop.getOccupiedSlots(),
                workshop.getAvailableSlots(),
                workshop.getStatus());
    }
}

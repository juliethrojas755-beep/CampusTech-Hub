package com.campustech.hub.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record WorkshopRequest(

        @NotBlank(message = "El título es obligatorio")
        @Size(max = 150, message = "El título no puede superar 150 caracteres")
        String title,

        @NotBlank(message = "La descripción es obligatoria")
        @Size(max = 2000, message = "La descripción no puede superar 2000 caracteres")
        String description,

        @NotBlank(message = "El nombre del mentor es obligatorio")
        @Size(max = 100, message = "El nombre del mentor no puede superar 100 caracteres")
        String mentorName,

        @NotBlank(message = "La categoría es obligatoria")
        @Size(max = 80, message = "La categoría no puede superar 80 caracteres")
        String category,

        @NotNull(message = "La fecha y hora son obligatorias")
        @Future(message = "La fecha del taller debe ser futura")
        LocalDateTime dateTime,

        // Integer y no int: así un campo ausente llega como null y @NotNull lo rechaza, en vez de convertirse en 0
        @NotNull(message = "La capacidad máxima es obligatoria")
        @Min(value = 1, message = "La capacidad máxima debe ser al menos 1")
        @Max(value = 500, message = "La capacidad máxima no puede superar 500")
        Integer maxCapacity
) {
}

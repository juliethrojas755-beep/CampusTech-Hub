package com.campustech.hub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResourceRequest(
        @NotBlank(message = "El título es obligatorio") @Size(max = 100) String title,
        @NotBlank(message = "La URL es obligatoria") @Size(max = 255) String resourceUrl
) {
}

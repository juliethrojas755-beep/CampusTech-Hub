package com.campustech.hub.dto;

import jakarta.validation.constraints.NotNull;

public record UserActiveRequest(

        @NotNull(message = "El estado activo es obligatorio")
        Boolean active
) {
}

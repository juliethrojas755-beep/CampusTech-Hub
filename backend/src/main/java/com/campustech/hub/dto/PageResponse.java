package com.campustech.hub.dto;

import org.springframework.data.domain.Page;

import java.util.List;

// Solo los datos que el frontend necesita: Page de Spring trae además detalles internos (pageable, sort) que
// cambian entre versiones y no deben ser parte del contrato de la API
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> de(Page<T> pagina) {
        return new PageResponse<>(
                pagina.getContent(),
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages());
    }
}

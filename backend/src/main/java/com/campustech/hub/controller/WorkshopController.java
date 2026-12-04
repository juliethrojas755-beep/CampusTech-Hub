package com.campustech.hub.controller;

import com.campustech.hub.dto.PageResponse;
import com.campustech.hub.dto.WorkshopRequest;
import com.campustech.hub.dto.WorkshopResponse;
import com.campustech.hub.dto.WorkshopStatusRequest;
import com.campustech.hub.model.WorkshopStatus;
import com.campustech.hub.service.WorkshopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workshops")
@Tag(name = "Talleres", description = "Gestión y consulta de talleres")
public class WorkshopController {
    private final WorkshopService workshopService;

    public WorkshopController(WorkshopService workshopService) {
        this.workshopService = workshopService;
    }

    @PostMapping
    @Operation(summary = "Crear un taller",
            description = "El taller nace en estado PROGRAMADO y sin cupos ocupados. Solo ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Taller creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    })
    public ResponseEntity<WorkshopResponse> crear(@Valid @RequestBody WorkshopRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workshopService.crear(request));
    }

    @GetMapping
    @Operation(summary = "Listar talleres paginados",
            description = "Filtros opcionales y combinables. Por defecto, del taller más próximo al más lejano, "
                    + "10 por página. Disponible para USER y ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de talleres"),
            @ApiResponse(responseCode = "400", description = "Estado, página, tamaño u orden inválidos"),
            @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    })
    public ResponseEntity<PageResponse<WorkshopResponse>> listar(
            @Parameter(description = "Estado del taller: PROGRAMADO, EN_CURSO, FINALIZADO o CANCELADO")
            @RequestParam(required = false) WorkshopStatus status,
            @Parameter(description = "Categoría exacta, sin distinguir mayúsculas", example = "Backend")
            @RequestParam(required = false) String category,
            @Parameter(description = "Texto a buscar en el título o en el nombre del mentor, sin distinguir mayúsculas",
                    example = "spring")
            @RequestParam(required = false) String search,
            @Parameter(description = "Número de página, empezando en 0", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Talleres por página, entre 1 y 50", example = "10")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Campo y dirección: dateTime, title o category, seguido de asc o desc",
                    example = "dateTime,asc")
            @RequestParam(defaultValue = "dateTime,asc") String sort) {
        return ResponseEntity.ok(workshopService.listar(status, category, search, page, size, sort));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver un taller",
            description = "Incluye los cupos ocupados y disponibles. Disponible para USER y ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Detalle del taller"),
            @ApiResponse(responseCode = "400", description = "El ID no es un número"),
            @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "404", description = "El taller no existe")
    })
    public ResponseEntity<WorkshopResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(workshopService.obtenerPorId(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar un taller",
            description = "Reemplaza los datos del taller. Los cupos ocupados y el estado no cambian aquí. Solo ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Taller actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN"),
            @ApiResponse(responseCode = "404", description = "El taller no existe"),
            @ApiResponse(responseCode = "409",
                    description = "El taller está FINALIZADO o CANCELADO, o la capacidad es menor que los cupos ocupados")
    })
    public ResponseEntity<WorkshopResponse> actualizar(@PathVariable Long id,
                                                       @Valid @RequestBody WorkshopRequest request) {
        return ResponseEntity.ok(workshopService.actualizar(id, request));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Cambiar el estado de un taller",
            description = "Transiciones válidas: PROGRAMADO → EN_CURSO o CANCELADO; EN_CURSO → FINALIZADO o CANCELADO. "
                    + "FINALIZADO y CANCELADO son estados finales. Solo ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "400", description = "Estado ausente o inválido"),
            @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN"),
            @ApiResponse(responseCode = "404", description = "El taller no existe"),
            @ApiResponse(responseCode = "409", description = "La transición de estado no está permitida")
    })
    public ResponseEntity<WorkshopResponse> cambiarEstado(@PathVariable Long id,
                                                          @Valid @RequestBody WorkshopStatusRequest request) {
        return ResponseEntity.ok(workshopService.cambiarEstado(id, request));
    }
}

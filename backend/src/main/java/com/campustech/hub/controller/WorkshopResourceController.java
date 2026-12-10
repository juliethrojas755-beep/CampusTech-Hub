package com.campustech.hub.controller;

import com.campustech.hub.dto.ResourceRequest;
import com.campustech.hub.dto.ResourceResponse;
import com.campustech.hub.service.WorkshopResourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/workshops/{workshopId}/resources")
@Tag(name = "Material de apoyo")
public class WorkshopResourceController {

    private final WorkshopResourceService resourceService;

    public WorkshopResourceController(WorkshopResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @PostMapping
    @Operation(summary = "Agregar material de apoyo a un taller", description = "Disponible para ADMIN")
    @ApiResponse(responseCode = "201", description = "Material agregado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "404", description = "El taller no existe")
    @ApiResponse(responseCode = "409", description = "El taller está cancelado")
    public ResponseEntity<ResourceResponse> addResource(@PathVariable Long workshopId,
                                                        @Valid @RequestBody ResourceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resourceService.addResource(workshopId, request));
    }

    @GetMapping
    @Operation(summary = "Listar materiales de un taller", description = "Disponible para ADMIN y USER")
    @ApiResponse(responseCode = "200", description = "Lista de materiales")
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    @ApiResponse(responseCode = "404", description = "El taller no existe")
    public ResponseEntity<List<ResourceResponse>> getResources(@PathVariable Long workshopId) {
        return ResponseEntity.ok(resourceService.getResourcesByWorkshop(workshopId));
    }
}

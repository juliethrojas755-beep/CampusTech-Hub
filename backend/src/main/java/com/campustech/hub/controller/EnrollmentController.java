package com.campustech.hub.controller;

import com.campustech.hub.dto.EnrollmentResponse;
import com.campustech.hub.exception.ErrorResponse;
import com.campustech.hub.service.EnrollmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Inscripciones",
        description = "Gestión de inscripciones y asistentes a talleres")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/workshops/{workshopId}/enroll")
    @Operation(
            summary = "Inscribirse en un taller",
            description = "Inscribe al usuario autenticado en un taller "
                    + "programado con cupos disponibles. Solo USER"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201",
                    description = "Inscripción realizada correctamente"),
            @ApiResponse(responseCode = "400",
                    description = "ID inválido"),
            @ApiResponse(responseCode = "401",
                    description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "403",
                    description = "El usuario no tiene rol USER"),
            @ApiResponse(responseCode = "404",
                    description = "Taller o usuario no encontrado"),
            @ApiResponse(responseCode = "409",
                    description = "Taller sin cupos, inscripción duplicada "
                            + "o estado no permitido")
    })
    public ResponseEntity<EnrollmentResponse> enroll(
            @PathVariable("workshopId") Long workshopId,
            Authentication authentication) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(enrollmentService.enroll(
                        workshopId, authentication.getName()));
    }

    @DeleteMapping("/workshops/{workshopId}/enroll")
    @Operation(
            summary = "Cancelar una inscripción",
            description = "Cancela la inscripción del usuario autenticado "
                    + "y libera un cupo del taller. Solo USER"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204",
                    description = "Inscripción cancelada correctamente"),
            @ApiResponse(responseCode = "400",
                    description = "ID inválido"),
            @ApiResponse(responseCode = "401",
                    description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "403",
                    description = "El usuario no tiene rol USER"),
            @ApiResponse(responseCode = "404",
                    description = "Taller, usuario o inscripción no encontrados"),
            @ApiResponse(responseCode = "409",
                    description = "El estado del taller no permite cancelar")
    })
    public ResponseEntity<Void> cancel(
            @PathVariable("workshopId") Long workshopId,
            Authentication authentication) {

        enrollmentService.cancel(
                workshopId, authentication.getName());

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/enrollments/my")
    @Operation(
            summary = "Consultar mis inscripciones",
            description = "Devuelve las inscripciones del usuario autenticado, "
                    + "ordenadas desde la más reciente. Solo USER"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Listado de inscripciones"),
            @ApiResponse(responseCode = "401",
                    description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "403",
                    description = "El usuario no tiene rol USER"),
            @ApiResponse(responseCode = "404",
                    description = "Usuario no encontrado")
    })
    public ResponseEntity<List<EnrollmentResponse>> myEnrollments(
            Authentication authentication) {

        return ResponseEntity.ok(
                enrollmentService.myEnrollments(
                        authentication.getName()));
    }

    @GetMapping(value = "/workshops/{workshopId}/enrollments/export", produces = "text/csv")
    @Operation(summary = "Descargar el CSV de asistentes de un taller",
            description = "Genera un archivo CSV con los asistentes inscritos en el taller. Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Archivo CSV generado correctamente",
                    content = @Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "400", description = "ID de taller inválido",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Token ausente o inválido",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "El usuario no tiene rol ADMIN",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Taller no encontrado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<byte[]> exportAttendees(@PathVariable("workshopId") Long workshopId) {
        StringBuilder csv = new StringBuilder("nombre,email,fecha de inscripción\r\n");
        for (EnrollmentResponse attendee : enrollmentService.attendeesByWorkshop(workshopId)) {
            csv.append(csvText(attendee.userName())).append(',')
                    .append(csvText(attendee.userEmail())).append(',')
                    .append(attendee.enrolledAt()).append("\r\n");
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"asistentes-" + workshopId + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String csvText(String value) {
        // Evita que una hoja de cálculo interprete el texto como una fórmula.
        String trimmed = value.stripLeading();
        if ((!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)
                || value.startsWith("\t") || value.startsWith("\r") || value.startsWith("\n")) {
            value = "'" + value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    @GetMapping("/workshops/{workshopId}/enrollments")
    @Operation(
            summary = "Consultar asistentes de un taller",
            description = "Devuelve los usuarios inscritos en un taller, "
                    + "ordenados por fecha de inscripción. Solo ADMIN"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Listado de asistentes"),
            @ApiResponse(responseCode = "400",
                    description = "ID inválido"),
            @ApiResponse(responseCode = "401",
                    description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "403",
                    description = "El usuario no tiene rol ADMIN"),
            @ApiResponse(responseCode = "404",
                    description = "Taller no encontrado")
    })
    public ResponseEntity<List<EnrollmentResponse>> attendeesByWorkshop(
            @PathVariable("workshopId") Long workshopId) {

        return ResponseEntity.ok(
                enrollmentService.attendeesByWorkshop(workshopId));
        @Operation( summary = "Registrar asistencia real de un inscrito", description = "Permite a un administrador marcar si el usuario asistió o no a un taller en estado EN_CURSO o FINALIZADO." ) @ApiResponses({ @ApiResponse(responseCode = "200", description = "Asistencia actualizada correctamente"), @ApiResponse(responseCode = "400", description = "Cuerpo de solicitud inválido"), @ApiResponse(responseCode = "403", description = "Acceso denegado (requiere rol ADMIN)"), @ApiResponse(responseCode = "404", description = "Inscripción no encontrada para ese usuario y taller"), @ApiResponse(responseCode = "409", description = "El taller está PROGRAMADO o CANCELADO") }) @PatchMapping("/api/workshops/{workshopId}/enrollments/{userId}/attendance") @PreAuthorize("hasRole('ADMIN')") public ResponseEntity updateAttendance( @PathVariable Long workshopId, @PathVariable Long userId, @Valid @RequestBody AttendanceRequest request )
        {
            return ResponseEntity.ok(enrollmentService.updateAttendance(workshopId, userId, request)); }
    }
}

package com.campustech.hub.dto;

import com.campustech.hub.model.Workshop;
import com.campustech.hub.model.WorkshopStatus;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class WorkshopDtoTest {
    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void crearValidador() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void cerrarFabrica() {
        fabrica.close();
    }

    private WorkshopRequest solicitudValida(LocalDateTime fecha, Integer capacidad) {
        return new WorkshopRequest("Spring Boot", "Introducción", "Ana", "Backend", fecha, capacidad);
    }

    private Set<String> camposConError(Object dto) {
        Set<ConstraintViolation<Object>> errores = validador.validate(dto);
        return errores.stream().map(e -> e.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    @Test
    void solicitudValida_noTieneErrores() {
        assertThat(camposConError(solicitudValida(LocalDateTime.now().plusDays(1), 30))).isEmpty();
    }

    @Test
    void fechaPasadaYCapacidadFueraDeRango_seRechazan() {
        assertThat(camposConError(solicitudValida(LocalDateTime.now().minusDays(1), 501)))
                .containsExactlyInAnyOrder("dateTime", "maxCapacity");
        assertThat(camposConError(solicitudValida(LocalDateTime.now().plusDays(1), 0)))
                .containsExactly("maxCapacity");
    }

    @Test
    void camposVaciosONulos_seRechazan() {
        WorkshopRequest vacia = new WorkshopRequest(" ", "", null, "x".repeat(81), null, null);

        assertThat(camposConError(vacia)).containsExactlyInAnyOrder(
                "title", "description", "mentorName", "category", "dateTime", "maxCapacity");
        assertThat(camposConError(new WorkshopStatusRequest(null))).containsExactly("status");
    }

    @Test
    void mapper_quitaEspaciosYCalculaCuposDisponibles() {
        LocalDateTime fecha = LocalDateTime.now().plusDays(2);
        Workshop taller = WorkshopMapper.toEntity(
                new WorkshopRequest("  Spring Boot ", " Intro ", " Ana ", " Backend ", fecha, 20));
        taller.ocuparCupo();

        WorkshopResponse respuesta = WorkshopMapper.toResponse(taller);

        assertThat(respuesta.title()).isEqualTo("Spring Boot");
        assertThat(respuesta.mentorName()).isEqualTo("Ana");
        assertThat(respuesta.category()).isEqualTo("Backend");
        assertThat(respuesta.dateTime()).isEqualTo(fecha);
        assertThat(respuesta.occupiedSlots()).isEqualTo(1);
        assertThat(respuesta.availableSlots()).isEqualTo(19);
        assertThat(respuesta.status()).isEqualTo(WorkshopStatus.PROGRAMADO);
    }
}

package com.campustech.hub.service;

import com.campustech.hub.dto.WorkshopRequest;
import com.campustech.hub.dto.WorkshopResponse;
import com.campustech.hub.dto.WorkshopStatusRequest;
import com.campustech.hub.exception.BadRequestException;
import com.campustech.hub.exception.BusinessRuleException;
import com.campustech.hub.exception.ResourceNotFoundException;
import com.campustech.hub.model.Workshop;
import com.campustech.hub.model.WorkshopStatus;
import com.campustech.hub.repository.WorkshopRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// Sin Spring: el repositorio es un simulacro, así se prueban solo las reglas del service y en milisegundos
@ExtendWith(MockitoExtension.class)
class WorkshopServiceTest {
    private static final LocalDateTime FECHA = LocalDateTime.now().plusDays(7);

    @Mock
    private WorkshopRepository workshopRepository;

    @InjectMocks
    private WorkshopService workshopService;

    private WorkshopRequest solicitud(int capacidad) {
        return new WorkshopRequest(" Spring Boot ", "Intro", "Ana", "Backend", FECHA, capacidad);
    }

    private Workshop taller(int capacidad) {
        return new Workshop("Spring Boot", "Intro", "Ana", "Backend", FECHA, capacidad);
    }

    @Test
    void crear_dejaElTallerProgramadoYSinCuposOcupados() {
        when(workshopRepository.save(any(Workshop.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        WorkshopResponse respuesta = workshopService.crear(solicitud(25));

        ArgumentCaptor<Workshop> guardado = ArgumentCaptor.forClass(Workshop.class);
        verify(workshopRepository).save(guardado.capture());
        assertThat(guardado.getValue().getStatus()).isEqualTo(WorkshopStatus.PROGRAMADO);
        assertThat(guardado.getValue().getOccupiedSlots()).isZero();
        assertThat(respuesta.title()).isEqualTo("Spring Boot");
        assertThat(respuesta.availableSlots()).isEqualTo(25);
    }

    @Test
    void obtenerPorIdInexistente_lanzaResourceNotFound() {
        when(workshopRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workshopService.obtenerPorId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("No existe un taller con ID 99");
    }

    @Test
    void transicionProhibida_lanzaBusinessRuleYNoCambiaNada() {
        Workshop finalizado = taller(20);
        finalizado.cambiarEstado(WorkshopStatus.EN_CURSO);
        finalizado.cambiarEstado(WorkshopStatus.FINALIZADO);
        when(workshopRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(finalizado));

        assertThatThrownBy(() -> workshopService.cambiarEstado(5L, new WorkshopStatusRequest(WorkshopStatus.EN_CURSO)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("No se puede cambiar un taller de FINALIZADO a EN_CURSO");
        assertThat(finalizado.getStatus()).isEqualTo(WorkshopStatus.FINALIZADO);
        verify(workshopRepository, never()).save(any());
    }

    @Test
    void capacidadMenorQueLosOcupados_lanzaBusinessRuleSinTocarLosDatos() {
        Workshop conInscritos = taller(10);
        conInscritos.ocuparCupo();
        conInscritos.ocuparCupo();
        conInscritos.ocuparCupo();
        when(workshopRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(conInscritos));

        assertThatThrownBy(() -> workshopService.actualizar(7L, solicitud(2)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La capacidad máxima no puede ser menor que los 3 cupos ocupados");
        assertThat(conInscritos.getMaxCapacity()).isEqualTo(10);
        verify(workshopRepository, never()).save(any());
    }

    @Test
    void actualizar_cargaElTallerConBloqueoYNoConFindById() {
        Workshop programado = taller(10);
        when(workshopRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(programado));

        WorkshopResponse respuesta = workshopService.actualizar(3L, solicitud(15));

        verify(workshopRepository).findByIdForUpdate(3L);
        verify(workshopRepository, never()).findById(anyLong());
        assertThat(respuesta.title()).isEqualTo("Spring Boot");
        assertThat(respuesta.maxCapacity()).isEqualTo(15);
    }

    @Test
    void cambiarEstado_tambienUsaBloqueoYEnTallerInexistenteResponde404() {
        when(workshopRepository.findByIdForUpdate(8L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workshopService.cambiarEstado(8L, new WorkshopStatusRequest(WorkshopStatus.EN_CURSO)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("No existe un taller con ID 8");
        verify(workshopRepository, never()).findById(anyLong());
    }

    @Test
    void ordenPorCampoNoPermitido_lanzaBadRequestSinConsultarLaBase() {
        assertThatThrownBy(() -> workshopService.listar(null, null, null, 0, 10, "password,asc"))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(workshopRepository);
    }
}

package com.campustech.hub.service;

import com.campustech.hub.exception.BusinessRuleException;
import com.campustech.hub.exception.DuplicateEnrollmentException;
import com.campustech.hub.exception.WorkshopFullException;
import com.campustech.hub.model.Enrollment;
import com.campustech.hub.model.User;
import com.campustech.hub.model.Workshop;
import com.campustech.hub.model.WorkshopStatus;
import com.campustech.hub.repository.EnrollmentRepository;
import com.campustech.hub.repository.UserRepository;
import com.campustech.hub.repository.WorkshopRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {
    @Mock EnrollmentRepository enrollments;
    @Mock UserRepository users;
    @Mock WorkshopRepository workshops;
    @Mock User user;
    @InjectMocks EnrollmentService service;

    private final String email = "qa@example.com";
    private final Workshop workshop = new Workshop("Java", "Práctica", "Ana", "Backend",
            LocalDateTime.of(2030, 3, 4, 9, 0), 1);

    @BeforeEach
    void prepararReserva() {
        when(users.findByEmailForUpdate(email)).thenReturn(Optional.of(user));
        when(workshops.findByIdForUpdate(1L)).thenReturn(Optional.of(workshop));
    }

    @Test
    void cupoLleno() {
        workshop.ocuparCupo();
        assertThrows(WorkshopFullException.class, () -> service.enroll(1L, email));
        verify(enrollments, never()).save(any());
    }

    @Test
    void inscripcionDuplicada() {
        when(user.getId()).thenReturn(2L);
        when(enrollments.existsByUserIdAndWorkshopId(2L, 1L)).thenReturn(true);
        assertThrows(DuplicateEnrollmentException.class, () -> service.enroll(1L, email));
        assertEquals(1, workshop.getAvailableSlots());
    }

    @Test
    void tallerNoProgramado() {
        workshop.cambiarEstado(WorkshopStatus.EN_CURSO);
        assertThrows(BusinessRuleException.class, () -> service.enroll(1L, email));
        verifyNoInteractions(enrollments);
    }

    @Test
    void cancelarLiberaCupo() {
        workshop.ocuparCupo();
        Enrollment enrollment = new Enrollment(user, workshop, LocalDateTime.now());
        when(user.getId()).thenReturn(2L);
        when(enrollments.findByUserIdAndWorkshopId(2L, 1L)).thenReturn(Optional.of(enrollment));
        service.cancel(1L, email);
        assertEquals(1, workshop.getAvailableSlots());
        verify(enrollments).delete(enrollment);
    }

    @Test
    void choqueDeHorarioConservaCupo() {
        when(user.getId()).thenReturn(2L);
        when(enrollments.existsByUserIdAndWorkshopStatusAndWorkshopDateTime(
                2L, WorkshopStatus.PROGRAMADO, workshop.getDateTime())).thenReturn(true);
        assertThrows(BusinessRuleException.class, () -> service.enroll(1L, email));
        assertEquals(1, workshop.getAvailableSlots());
        verify(enrollments, never()).save(any());
    }
}

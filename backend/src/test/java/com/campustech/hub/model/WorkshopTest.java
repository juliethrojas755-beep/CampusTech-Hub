package com.campustech.hub.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkshopTest {

    private Workshop tallerCon(int capacidad) {
        return new Workshop("Spring Boot", "Introducción", "Ana", "Backend",
                LocalDateTime.now().plusDays(3), capacidad);
    }

    @Test
    void tallerNuevo_quedaProgramadoYSinCuposOcupados() {
        Workshop taller = tallerCon(10);

        assertEquals(WorkshopStatus.PROGRAMADO, taller.getStatus());
        assertEquals(0, taller.getOccupiedSlots());
        assertEquals(10, taller.getAvailableSlots());
    }

    @Test
    void capacidadMenorQueUno_seRechaza() {
        assertThrows(IllegalArgumentException.class, () -> tallerCon(0));
    }

    @Test
    void ocuparCupo_sinCuposDisponibles_lanzaExcepcion() {
        Workshop taller = tallerCon(1);
        taller.ocuparCupo();

        assertFalse(taller.tieneCuposDisponibles());
        assertEquals(0, taller.getAvailableSlots());
        assertThrows(IllegalStateException.class, taller::ocuparCupo);
    }

    @Test
    void liberarCupo_sinCuposOcupados_lanzaExcepcion() {
        Workshop taller = tallerCon(2);

        assertThrows(IllegalStateException.class, taller::liberarCupo);

        taller.ocuparCupo();
        taller.liberarCupo();
        assertEquals(0, taller.getOccupiedSlots());
        assertTrue(taller.tieneCuposDisponibles());
    }

    @Test
    void actualizarDatos_capacidadMenorQueOcupados_seRechaza() {
        Workshop taller = tallerCon(3);
        taller.ocuparCupo();
        taller.ocuparCupo();

        assertThrows(IllegalArgumentException.class, () -> taller.actualizarDatos(
                "Spring Boot", "Introducción", "Ana", "Backend", LocalDateTime.now().plusDays(3), 1));

        taller.actualizarDatos("Spring Boot 2", "Avanzado", "Luis", "Backend",
                LocalDateTime.now().plusDays(5), 2);
        assertEquals(2, taller.getMaxCapacity());
        assertEquals("Spring Boot 2", taller.getTitle());
    }

    @Test
    void cambiarEstado_nulo_seRechaza() {
        Workshop taller = tallerCon(5);

        assertThrows(IllegalArgumentException.class, () -> taller.cambiarEstado(null));

        taller.cambiarEstado(WorkshopStatus.CANCELADO);
        assertEquals(WorkshopStatus.CANCELADO, taller.getStatus());
    }
}

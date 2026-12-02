package com.campustech.hub.model;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class WorkshopStatusTest {

    private Set<WorkshopStatus> destinosPermitidos(WorkshopStatus origen) {
        Set<WorkshopStatus> destinos = EnumSet.noneOf(WorkshopStatus.class);
        for (WorkshopStatus destino : WorkshopStatus.values()) {
            if (origen.canTransitionTo(destino)) {
                destinos.add(destino);
            }
        }
        return destinos;
    }

    @Test
    void cadaEstado_soloPermiteSusTransicionesDefinidas() {
        assertThat(destinosPermitidos(WorkshopStatus.PROGRAMADO))
                .containsExactlyInAnyOrder(WorkshopStatus.EN_CURSO, WorkshopStatus.CANCELADO);
        assertThat(destinosPermitidos(WorkshopStatus.EN_CURSO))
                .containsExactlyInAnyOrder(WorkshopStatus.FINALIZADO, WorkshopStatus.CANCELADO);
        assertThat(destinosPermitidos(WorkshopStatus.FINALIZADO)).isEmpty();
        assertThat(destinosPermitidos(WorkshopStatus.CANCELADO)).isEmpty();
    }
}

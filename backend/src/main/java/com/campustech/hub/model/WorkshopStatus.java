package com.campustech.hub.model;

public enum WorkshopStatus {
    PROGRAMADO,
    EN_CURSO,
    FINALIZADO,
    CANCELADO;

    // switch exhaustivo: si alguien agrega un estado nuevo, el código no compila hasta definir sus transiciones
    public boolean canTransitionTo(WorkshopStatus destino) {
        return switch (this) {
            case PROGRAMADO -> destino == EN_CURSO || destino == CANCELADO;
            case EN_CURSO -> destino == FINALIZADO || destino == CANCELADO;
            case FINALIZADO, CANCELADO -> false;
        };
    }
}

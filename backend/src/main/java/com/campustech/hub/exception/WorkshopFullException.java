package com.campustech.hub.exception;

public class WorkshopFullException extends BusinessRuleException {
    public WorkshopFullException() {
        super("El taller no tiene cupos disponibles");
    }

    public WorkshopFullException(String message) {
        super(message);
    }
}

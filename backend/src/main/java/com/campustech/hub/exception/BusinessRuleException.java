package com.campustech.hub.exception;

// Base de las reglas de negocio violadas: el manejador global la traduce a 409 junto con todas sus hijas
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}

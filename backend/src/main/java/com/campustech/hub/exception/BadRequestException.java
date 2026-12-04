package com.campustech.hub.exception;

// Parámetros de la solicitud que el cliente puede corregir (paginación, orden): se responde 400, nunca 500
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}

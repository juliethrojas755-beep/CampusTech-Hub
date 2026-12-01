package com.campustech.hub.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> manejarNoEncontrado(ResourceNotFoundException excepcion,
                                                             HttpServletRequest request) {
        return responder(HttpStatus.NOT_FOUND, excepcion.getMessage(), request);
    }

    // Cubre también WorkshopFullException y DuplicateEnrollmentException porque heredan de BusinessRuleException
    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ErrorResponse> manejarReglaDeNegocio(BusinessRuleException excepcion,
                                                               HttpServletRequest request) {
        return responder(HttpStatus.CONFLICT, excepcion.getMessage(), request);
    }

    // Mensaje genérico a propósito: el detalle de la base de datos revela nombres de tablas y restricciones
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> manejarIntegridadDeDatos(DataIntegrityViolationException excepcion,
                                                                  HttpServletRequest request) {
        return responder(HttpStatus.CONFLICT,
                "La operación entra en conflicto con datos existentes", request);
    }

    private ResponseEntity<ErrorResponse> responder(HttpStatus estado, String mensaje, HttpServletRequest request) {
        return ResponseEntity.status(estado).body(ErrorResponse.of(estado, mensaje, request.getRequestURI()));
    }
}

package com.campustech.hub.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger registro = LoggerFactory.getLogger(GlobalExceptionHandler.class);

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

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse> manejarSolicitudInvalida(BadRequestException excepcion,
                                                                  HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST, excepcion.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> manejarValidacion(MethodArgumentNotValidException excepcion,
                                                           HttpServletRequest request) {
        // LinkedHashMap y putIfAbsent: un mensaje por campo (el primero) y en un orden estable para el frontend
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError error : excepcion.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        HttpStatus estado = HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(estado).body(ErrorResponse.of(
                estado, "Hay datos inválidos en la solicitud", request.getRequestURI(), errores));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> manejarJsonMalFormado(HttpMessageNotReadableException excepcion,
                                                               HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST,
                "El cuerpo de la solicitud no es un JSON válido o tiene valores con un formato incorrecto", request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> manejarTipoIncorrecto(MethodArgumentTypeMismatchException excepcion,
                                                               HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST,
                "El parámetro '" + excepcion.getName() + "' tiene un valor inválido", request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> manejarParametroFaltante(MissingServletRequestParameterException excepcion,
                                                                  HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST,
                "Falta el parámetro obligatorio '" + excepcion.getParameterName() + "'", request);
    }

    // Se respeta su mensaje porque AuthService ya lo arma pensando en el usuario (credenciales o cuenta desactivada)
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> manejarCredencialesInvalidas(BadCredentialsException excepcion,
                                                                      HttpServletRequest request) {
        return responder(HttpStatus.UNAUTHORIZED, excepcion.getMessage(), request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> manejarAutenticacion(AuthenticationException excepcion,
                                                              HttpServletRequest request) {
        return responder(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión con un token válido", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> manejarAccesoDenegado(AccessDeniedException excepcion,
                                                               HttpServletRequest request) {
        return responder(HttpStatus.FORBIDDEN, "No tienes permisos para realizar esta acción", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarInesperado(Exception excepcion, HttpServletRequest request) {
        // Las excepciones propias de Spring MVC (405, 415, 404 de recurso) traen su código 4xx: no son fallos del servidor
        if (excepcion instanceof org.springframework.web.ErrorResponse errorDeSpring
                && errorDeSpring.getStatusCode().is4xxClientError()) {
            HttpStatus estado = HttpStatus.valueOf(errorDeSpring.getStatusCode().value());
            return responder(estado, mensajeParaErrorDeCliente(excepcion), request);
        }

        // El detalle solo va al log del servidor; al cliente nunca le llega el stack trace
        registro.error("Error inesperado en {} {}", request.getMethod(), request.getRequestURI(), excepcion);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error inesperado. Intenta de nuevo más tarde", request);
    }

    private String mensajeParaErrorDeCliente(Exception excepcion) {
        if (excepcion instanceof HttpRequestMethodNotSupportedException) {
            return "El método HTTP no está permitido en esta ruta";
        }
        if (excepcion instanceof HttpMediaTypeNotSupportedException) {
            return "El tipo de contenido no es compatible; envía application/json";
        }
        if (excepcion instanceof NoResourceFoundException) {
            return "El recurso solicitado no existe";
        }
        return "La solicitud no es válida";
    }

    private ResponseEntity<ErrorResponse> responder(HttpStatus estado, String mensaje, HttpServletRequest request) {
        return ResponseEntity.status(estado).body(ErrorResponse.of(estado, mensaje, request.getRequestURI()));
    }
}

package com.campustech.hub.exception;

public class DuplicateEnrollmentException extends BusinessRuleException {
    public DuplicateEnrollmentException() {
        super("Ya estás inscrito en este taller");
    }

    public DuplicateEnrollmentException(String message) {
        super(message);
    }
}

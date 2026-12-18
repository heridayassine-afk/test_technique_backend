package com.maiia.pro.controller;

import com.maiia.pro.exception.PatientNotFoundException;
import com.maiia.pro.exception.SlotUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns the business exceptions the API can raise into HTTP answers, in the standard
 * problem format (RFC 9457: {@code type}, {@code title}, {@code status}, {@code detail}).
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(SlotUnavailableException.class)
    public ProblemDetail slotUnavailable(SlotUnavailableException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(PatientNotFoundException.class)
    public ProblemDetail patientNotFound(PatientNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }
}

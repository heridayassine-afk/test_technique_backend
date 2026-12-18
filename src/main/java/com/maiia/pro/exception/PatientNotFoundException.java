package com.maiia.pro.exception;

/**
 * Thrown when a booking names a patient that does not exist. Answered with 404 Not Found.
 */
public class PatientNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PatientNotFoundException(Integer patientId) {
        super("Patient " + patientId + " does not exist");
    }
}

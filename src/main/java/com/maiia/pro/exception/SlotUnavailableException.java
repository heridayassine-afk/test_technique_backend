package com.maiia.pro.exception;

import java.time.LocalDateTime;

/**
 * Thrown when a booking does not match any availability of the practitioner: wrong dates,
 * wrong practitioner, or a slot already booked. Answered with 409 Conflict.
 */
public class SlotUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SlotUnavailableException(Integer practitionerId, LocalDateTime start, LocalDateTime end) {
        super("Practitioner " + practitionerId + " has no availability [" + start + ", " + end + ")");
    }
}

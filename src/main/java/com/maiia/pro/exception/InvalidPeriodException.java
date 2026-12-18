package com.maiia.pro.exception;

import java.time.LocalDateTime;

/**
 * Thrown when a time slot or an appointment does not end after it starts (BR-07):
 * such data is inconsistent, so generation fails instead of silently ignoring it.
 * Unchecked, so the surrounding transaction rolls back.
 */
public class InvalidPeriodException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidPeriodException(Integer practitionerId, String kind, Integer id,
                                  LocalDateTime start, LocalDateTime end) {
        super("Practitioner " + practitionerId + " has an invalid " + kind + " #" + id
                + " [" + start + ", " + end + "): its end must be after its start");
    }
}

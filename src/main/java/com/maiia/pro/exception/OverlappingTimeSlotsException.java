package com.maiia.pro.exception;

import com.maiia.pro.entity.TimeSlot;

/**
 * Thrown when two time slots of the same practitioner overlap: the period they share
 * would otherwise be offered twice. Unchecked, so the surrounding transaction rolls back.
 */
public class OverlappingTimeSlotsException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public OverlappingTimeSlotsException(Integer practitionerId, TimeSlot first, TimeSlot second) {
        super("Practitioner " + practitionerId + " has overlapping time slots: "
                + describe(first) + " and " + describe(second));
    }

    private static String describe(TimeSlot timeSlot) {
        return "#" + timeSlot.getId() + " [" + timeSlot.getStartDate() + ", " + timeSlot.getEndDate() + ")";
    }
}

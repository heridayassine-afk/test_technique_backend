package com.maiia.pro.dto;

import com.maiia.pro.entity.TimeSlot;

import java.time.LocalDateTime;

/**
 * A time slot of a practitioner as the API returns it.
 */
public record TimeSlotResponse(Integer id, Integer practitionerId, LocalDateTime startDate, LocalDateTime endDate) {

    public static TimeSlotResponse from(TimeSlot timeSlot) {
        return new TimeSlotResponse(timeSlot.getId(), timeSlot.getPractitionerId(),
                timeSlot.getStartDate(), timeSlot.getEndDate());
    }
}

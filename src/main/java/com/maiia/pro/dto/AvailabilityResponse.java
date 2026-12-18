package com.maiia.pro.dto;

import com.maiia.pro.entity.Availability;

import java.time.LocalDateTime;

/**
 * A bookable availability as the API returns it. Same fields as the entity, which stays internal.
 */
public record AvailabilityResponse(Integer id, Integer practitionerId, LocalDateTime startDate, LocalDateTime endDate) {

    public static AvailabilityResponse from(Availability availability) {
        return new AvailabilityResponse(availability.getId(), availability.getPractitionerId(),
                availability.getStartDate(), availability.getEndDate());
    }
}

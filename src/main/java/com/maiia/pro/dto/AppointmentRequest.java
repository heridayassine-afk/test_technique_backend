package com.maiia.pro.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Body of {@code POST /appointments}: the client sends the dates of the availability it chose.
 * Every field is required (400 Bad Request otherwise).
 */
public record AppointmentRequest(@NotNull Integer practitionerId, @NotNull Integer patientId,
                                 @NotNull LocalDateTime startDate, @NotNull LocalDateTime endDate) {
}

package com.maiia.pro.dto;

import com.maiia.pro.entity.Appointment;

import java.time.LocalDateTime;

/**
 * An appointment as the API returns it. Same fields as the entity, which stays internal.
 */
public record AppointmentResponse(Integer id, Integer practitionerId, Integer patientId,
                                  LocalDateTime startDate, LocalDateTime endDate) {

    public static AppointmentResponse from(Appointment appointment) {
        return new AppointmentResponse(appointment.getId(), appointment.getPractitionerId(),
                appointment.getPatientId(), appointment.getStartDate(), appointment.getEndDate());
    }
}

package com.maiia.pro.dto;

import com.maiia.pro.entity.Patient;

import java.time.LocalDate;

/**
 * A patient as the API returns it. Same fields as the entity, which stays internal.
 */
public record PatientResponse(Integer id, String firstName, String lastName, LocalDate birthDate) {

    public static PatientResponse from(Patient patient) {
        return new PatientResponse(patient.getId(), patient.getFirstName(), patient.getLastName(), patient.getBirthDate());
    }
}

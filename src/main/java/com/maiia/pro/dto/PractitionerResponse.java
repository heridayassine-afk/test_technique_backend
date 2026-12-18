package com.maiia.pro.dto;

import com.maiia.pro.entity.Practitioner;

/**
 * A practitioner as the API returns it. Same fields as the entity, which stays internal.
 */
public record PractitionerResponse(Integer id, String firstName, String lastName, String speciality) {

    public static PractitionerResponse from(Practitioner practitioner) {
        return new PractitionerResponse(practitioner.getId(), practitioner.getFirstName(),
                practitioner.getLastName(), practitioner.getSpeciality());
    }
}

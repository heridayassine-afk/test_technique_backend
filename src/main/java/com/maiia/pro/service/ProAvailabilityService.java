package com.maiia.pro.service;

import com.maiia.pro.entity.Appointment;
import com.maiia.pro.entity.Availability;
import com.maiia.pro.entity.TimeSlot;
import com.maiia.pro.exception.OverlappingTimeSlotsException;
import com.maiia.pro.repository.AppointmentRepository;
import com.maiia.pro.repository.AvailabilityRepository;
import com.maiia.pro.repository.TimeSlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Generates and stores the bookable availabilities of a practitioner.
 * The computation itself is done by {@link AvailabilityCalculator}; this service reads the inputs
 * and replaces the stored availabilities.
 */
@Service
@RequiredArgsConstructor
public class ProAvailabilityService {

    private final AvailabilityRepository availabilityRepository;
    private final AppointmentRepository appointmentRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final AvailabilityCalculator availabilityCalculator;

    public List<Availability> findByPractitionerId(Integer practitionerId) {
        return availabilityRepository.findByPractitionerId(practitionerId);
    }

    /**
     * Regenerates and stores all availabilities of a practitioner (rules: see {@link AvailabilityCalculator}).
     * Everything is computed before the first write: if the computation fails (for instance with
     * {@link OverlappingTimeSlotsException}), the previous availabilities are kept. Otherwise they are
     * replaced, so calling it again creates no duplicates.
     *
     * @return the stored availabilities
     */
    @Transactional
    public List<Availability> generateAvailabilities(Integer practitionerId) {
        List<TimeSlot> timeSlots = timeSlotRepository.findByPractitionerId(practitionerId);
        List<Appointment> appointments = appointmentRepository.findByPractitionerId(practitionerId);

        List<Availability> availabilities = availabilityCalculator.compute(practitionerId, timeSlots, appointments);

        availabilityRepository.deleteByPractitionerId(practitionerId);
        return availabilityRepository.saveAll(availabilities);
    }
}

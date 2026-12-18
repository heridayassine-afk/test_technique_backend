package com.maiia.pro.service;

import com.maiia.pro.dto.AppointmentRequest;
import com.maiia.pro.entity.Appointment;
import com.maiia.pro.entity.Availability;
import com.maiia.pro.exception.PatientNotFoundException;
import com.maiia.pro.exception.SlotUnavailableException;
import com.maiia.pro.repository.AppointmentRepository;
import com.maiia.pro.repository.AvailabilityRepository;
import com.maiia.pro.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProAppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final AvailabilityRepository availabilityRepository;
    private final PatientRepository patientRepository;

    public Appointment find(Integer appointmentId) {
        return appointmentRepository.findById(appointmentId).orElseThrow();
    }

    public List<Appointment> findAll() {
        return appointmentRepository.findAll();
    }

    public List<Appointment> findByPractitionerId(Integer practitionerId) {
        return appointmentRepository.findByPractitionerId(practitionerId);
    }

    /**
     * Books the availability of the practitioner that has exactly the requested dates:
     * the availability is removed and the appointment stored, in one transaction.
     *
     * @throws PatientNotFoundException if the patient does not exist
     * @throws SlotUnavailableException if no availability matches, or if another booking removed it first
     */
    @Transactional
    public Appointment book(AppointmentRequest request) {
        if (!patientRepository.existsById(request.patientId())) {
            throw new PatientNotFoundException(request.patientId());
        }
        Availability availability = availabilityRepository
                .findByPractitionerIdAndStartDateAndEndDate(request.practitionerId(), request.startDate(), request.endDate())
                .orElseThrow(() -> unavailable(request));
        if (availabilityRepository.deleteOne(availability.getId()) == 0) {
            throw unavailable(request); // booked by someone else since it was read
        }

        return appointmentRepository.save(Appointment.builder()
                .practitionerId(request.practitionerId())
                .patientId(request.patientId())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .build());
    }

    private static SlotUnavailableException unavailable(AppointmentRequest request) {
        return new SlotUnavailableException(request.practitionerId(), request.startDate(), request.endDate());
    }
}

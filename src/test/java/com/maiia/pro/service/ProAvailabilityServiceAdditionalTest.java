package com.maiia.pro.service;

import com.maiia.pro.EntityFactory;
import com.maiia.pro.entity.Availability;
import com.maiia.pro.entity.Practitioner;
import com.maiia.pro.exception.InvalidPeriodException;
import com.maiia.pro.exception.OverlappingTimeSlotsException;
import com.maiia.pro.repository.AppointmentRepository;
import com.maiia.pro.repository.PractitionerRepository;
import com.maiia.pro.repository.TimeSlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Integration tests of availability generation, complementing {@link ProAvailabilityServiceTest}:
 * only what depends on the database (what is read, stored and replaced).
 * The computation rules are unit-tested in {@link AvailabilityCalculatorTest}.
 */
@SpringBootTest
class ProAvailabilityServiceAdditionalTest {

    private static final Integer PATIENT_ID = 657679;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final LocalDateTime DAY = LocalDateTime.of(2020, 2, 5, 0, 0);

    private final EntityFactory entityFactory = new EntityFactory();

    @Autowired
    private ProAvailabilityService proAvailabilityService;
    @Autowired
    private PractitionerRepository practitionerRepository;
    @Autowired
    private TimeSlotRepository timeSlotRepository;
    @Autowired
    private AppointmentRepository appointmentRepository;

    private Integer practitionerId;

    @BeforeEach
    void createPractitioner() {
        Practitioner practitioner = practitionerRepository.save(entityFactory.createPractitioner());
        practitionerId = practitioner.getId();
    }

    @Test
    void generatedAvailabilitiesAreStored() {
        timeSlot("14:00", "14:30");
        timeSlot("09:00", "09:40");
        appointment("09:15", "09:30");

        List<String> generated = format(proAvailabilityService.generateAvailabilities(practitionerId));

        assertEquals(List.of("09:00-09:15", "09:30-09:45", "14:00-14:15", "14:15-14:30"), generated);
        assertEquals(generated, format(proAvailabilityService.findByPractitionerId(practitionerId)));
    }

    @Test
    void rejectedGenerationKeepsPreviousAvailabilities() {
        timeSlot("09:00", "10:00");
        proAvailabilityService.generateAvailabilities(practitionerId);

        timeSlot("09:30", "10:30");
        assertThrows(OverlappingTimeSlotsException.class,
                () -> proAvailabilityService.generateAvailabilities(practitionerId));

        assertEquals(List.of("09:00-09:15", "09:15-09:30", "09:30-09:45", "09:45-10:00"),
                format(proAvailabilityService.findByPractitionerId(practitionerId)));
    }

    @Test
    void appointmentOfAnotherPractitionerHasNoEffect() {
        timeSlot("11:00", "12:00");
        Integer otherPractitionerId = practitionerRepository.save(entityFactory.createPractitioner()).getId();
        appointmentRepository.save(entityFactory.createAppointment(otherPractitionerId, PATIENT_ID,
                at("11:00"), at("11:15")));

        assertEquals(List.of("11:00-11:15", "11:15-11:30", "11:30-11:45", "11:45-12:00"),
                format(proAvailabilityService.generateAvailabilities(practitionerId)));
    }

    @Test
    void regenerationAfterNewAppointmentRemovesTheBookedSlot() {
        timeSlot("11:00", "12:00");
        proAvailabilityService.generateAvailabilities(practitionerId);

        appointment("11:15", "11:30");
        proAvailabilityService.generateAvailabilities(practitionerId);

        assertEquals(List.of("11:00-11:15", "11:30-11:45", "11:45-12:00"),
                format(proAvailabilityService.findByPractitionerId(practitionerId)));
    }

    @Test
    void invalidAppointmentIsRejected() {
        timeSlot("09:00", "10:00");
        appointment("09:30", "09:15");

        assertThrows(InvalidPeriodException.class, () -> proAvailabilityService.generateAvailabilities(practitionerId));
    }

    // --- helpers ---

    private void timeSlot(String start, String end) {
        timeSlotRepository.save(entityFactory.createTimeSlot(practitionerId, at(start), at(end)));
    }

    private void appointment(String start, String end) {
        appointmentRepository.save(entityFactory.createAppointment(practitionerId, PATIENT_ID, at(start), at(end)));
    }

    private static LocalDateTime at(String time) {
        String[] parts = time.split(":");
        return DAY.withHour(Integer.parseInt(parts[0])).withMinute(Integer.parseInt(parts[1]));
    }

    private static List<String> format(List<Availability> availabilities) {
        return availabilities.stream()
                .sorted(Comparator.comparing(Availability::getStartDate))
                .map(a -> a.getStartDate().format(TIME) + "-" + a.getEndDate().format(TIME))
                .toList();
    }
}

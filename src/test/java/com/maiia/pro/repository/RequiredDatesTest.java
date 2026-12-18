package com.maiia.pro.repository;

import com.maiia.pro.EntityFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Time slots and appointments always have both dates: one without a start or an end cannot be stored.
 * The availability computation can therefore rely on these dates being present.
 */
@SpringBootTest
class RequiredDatesTest {

    private static final Integer PATIENT_ID = 657679;
    private static final LocalDateTime NINE = LocalDateTime.of(2020, 2, 5, 9, 0);

    private final EntityFactory entityFactory = new EntityFactory();

    @Autowired
    private PractitionerRepository practitionerRepository;
    @Autowired
    private TimeSlotRepository timeSlotRepository;
    @Autowired
    private AppointmentRepository appointmentRepository;

    private Integer practitionerId;

    @BeforeEach
    void createPractitioner() {
        practitionerId = practitionerRepository.save(entityFactory.createPractitioner()).getId();
    }

    @Test
    void timeSlotWithoutStartCannotBeStored() {
        assertThrows(DataIntegrityViolationException.class,
                () -> timeSlotRepository.save(entityFactory.createTimeSlot(practitionerId, null, NINE)));
    }

    @Test
    void timeSlotWithoutEndCannotBeStored() {
        assertThrows(DataIntegrityViolationException.class,
                () -> timeSlotRepository.save(entityFactory.createTimeSlot(practitionerId, NINE, null)));
    }

    @Test
    void appointmentWithoutStartCannotBeStored() {
        assertThrows(DataIntegrityViolationException.class,
                () -> appointmentRepository.save(entityFactory.createAppointment(practitionerId, PATIENT_ID, null, NINE)));
    }

    @Test
    void appointmentWithoutEndCannotBeStored() {
        assertThrows(DataIntegrityViolationException.class,
                () -> appointmentRepository.save(entityFactory.createAppointment(practitionerId, PATIENT_ID, NINE, null)));
    }
}

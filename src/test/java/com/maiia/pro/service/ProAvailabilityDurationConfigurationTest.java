package com.maiia.pro.service;

import com.maiia.pro.EntityFactory;
import com.maiia.pro.entity.Availability;
import com.maiia.pro.repository.PractitionerRepository;
import com.maiia.pro.repository.TimeSlotRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The availability duration comes from the maiia.availability.duration property.
 * <p>
 * Changing a property starts a second Spring context. It gets its own in-memory database: sharing
 * {@code jdbc:h2:mem:maiia} with the default context would recreate the schema and the id sequence
 * under it, and both contexts would then hand out the same availability ids.
 */
@SpringBootTest(properties = {
        "maiia.availability.duration=PT10M",
        "spring.datasource.url=jdbc:h2:mem:maiia-duration-test"
})
class ProAvailabilityDurationConfigurationTest {

    private final EntityFactory entityFactory = new EntityFactory();

    @Autowired
    private ProAvailabilityService proAvailabilityService;
    @Autowired
    private PractitionerRepository practitionerRepository;
    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Test
    void availabilitiesLastTheConfiguredDuration() {
        Integer practitionerId = practitionerRepository.save(entityFactory.createPractitioner()).getId();
        LocalDateTime start = LocalDateTime.of(2020, 2, 5, 11, 0);
        timeSlotRepository.save(entityFactory.createTimeSlot(practitionerId, start, start.plusHours(1)));

        List<Availability> availabilities = proAvailabilityService.generateAvailabilities(practitionerId);

        assertEquals(6, availabilities.size());
        assertTrue(availabilities.stream()
                .allMatch(a -> Duration.between(a.getStartDate(), a.getEndDate()).equals(Duration.ofMinutes(10))));
    }
}

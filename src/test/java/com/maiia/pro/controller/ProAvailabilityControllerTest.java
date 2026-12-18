package com.maiia.pro.controller;

import com.maiia.pro.EntityFactory;
import com.maiia.pro.repository.PractitionerRepository;
import com.maiia.pro.repository.TimeSlotRepository;
import com.maiia.pro.service.ProAvailabilityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * JSON of GET /availabilities, which the client reads to show the bookable slots of a practitioner.
 */
@SpringBootTest
class ProAvailabilityControllerTest {

    private static final LocalDateTime DAY = LocalDateTime.of(2020, 2, 5, 0, 0);

    private final EntityFactory entityFactory = new EntityFactory();

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private PractitionerRepository practitionerRepository;
    @Autowired
    private TimeSlotRepository timeSlotRepository;
    @Autowired
    private ProAvailabilityService proAvailabilityService;

    @Test
    void storedAvailabilitiesOfThePractitionerAreListed() throws Exception {
        Integer practitionerId = practitionerRepository.save(entityFactory.createPractitioner()).getId();
        timeSlotRepository.save(entityFactory.createTimeSlot(practitionerId, DAY.withHour(9), DAY.withHour(9).withMinute(30)));
        proAvailabilityService.generateAvailabilities(practitionerId);
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

        mockMvc.perform(get("/availabilities").param("practitionerId", practitionerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].practitionerId").value(practitionerId))
                .andExpect(jsonPath("$[0].startDate").value("2020-02-05T09:00:00"))
                .andExpect(jsonPath("$[0].endDate").value("2020-02-05T09:15:00"))
                .andExpect(jsonPath("$[1].startDate").value("2020-02-05T09:15:00"))
                .andExpect(jsonPath("$[0].length()").value(4));
    }
}

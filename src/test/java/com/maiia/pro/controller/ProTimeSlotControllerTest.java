package com.maiia.pro.controller;

import com.maiia.pro.EntityFactory;
import com.maiia.pro.repository.PractitionerRepository;
import com.maiia.pro.repository.TimeSlotRepository;
import org.junit.jupiter.api.BeforeEach;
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
 * HTTP behavior of GET /timeslots, which the client calls to display the time slots.
 * The database is shared with other test classes, so results are filtered by practitioner.
 */
@SpringBootTest
class ProTimeSlotControllerTest {

    private static final LocalDateTime DAY = LocalDateTime.of(2020, 2, 5, 0, 0);

    private final EntityFactory entityFactory = new EntityFactory();

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private PractitionerRepository practitionerRepository;
    @Autowired
    private TimeSlotRepository timeSlotRepository;

    private MockMvc mockMvc;
    private Integer firstPractitionerId;
    private Integer secondPractitionerId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        firstPractitionerId = practitionerRepository.save(entityFactory.createPractitioner()).getId();
        secondPractitionerId = practitionerRepository.save(entityFactory.createPractitioner()).getId();
        timeSlotRepository.save(entityFactory.createTimeSlot(firstPractitionerId, DAY.withHour(9), DAY.withHour(10)));
        timeSlotRepository.save(entityFactory.createTimeSlot(secondPractitionerId, DAY.withHour(14), DAY.withHour(15)));
    }

    @Test
    void allTimeSlotsAreListed() throws Exception {
        mockMvc.perform(get("/timeslots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.practitionerId == " + firstPractitionerId + ")].startDate").value("2020-02-05T09:00:00"))
                .andExpect(jsonPath("$[?(@.practitionerId == " + secondPractitionerId + ")].startDate").value("2020-02-05T14:00:00"));
    }

    @Test
    void timeSlotsCanBeFilteredByPractitioner() throws Exception {
        mockMvc.perform(get("/timeslots").param("practitionerId", firstPractitionerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].practitionerId").value(firstPractitionerId))
                .andExpect(jsonPath("$[0].startDate").value("2020-02-05T09:00:00"))
                .andExpect(jsonPath("$[0].endDate").value("2020-02-05T10:00:00"))
                .andExpect(jsonPath("$[0].length()").value(4));
    }
}

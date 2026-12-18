package com.maiia.pro.controller;

import com.jayway.jsonpath.JsonPath;
import com.maiia.pro.EntityFactory;
import com.maiia.pro.entity.Appointment;
import com.maiia.pro.entity.Availability;
import com.maiia.pro.entity.Patient;
import com.maiia.pro.repository.AppointmentRepository;
import com.maiia.pro.repository.PatientRepository;
import com.maiia.pro.repository.PractitionerRepository;
import com.maiia.pro.repository.TimeSlotRepository;
import com.maiia.pro.service.ProAvailabilityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Booking an appointment through the API: it must match exactly one availability of the practitioner,
 * which is then removed. The rest of the practitioner's availabilities is kept.
 */
@SpringBootTest
class ProAppointmentControllerTest {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final LocalDateTime DAY = LocalDateTime.of(2020, 2, 5, 0, 0);

    private final EntityFactory entityFactory = new EntityFactory();

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private PractitionerRepository practitionerRepository;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private TimeSlotRepository timeSlotRepository;
    @Autowired
    private AppointmentRepository appointmentRepository;
    @Autowired
    private ProAvailabilityService proAvailabilityService;

    private MockMvc mockMvc;
    private Integer practitionerId;
    private Integer patientId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        practitionerId = practitionerRepository.save(entityFactory.createPractitioner()).getId();
        patientId = patientRepository.save(Patient.builder().firstName("Jeanne").lastName("Martin").build()).getId();
        timeSlotRepository.save(entityFactory.createTimeSlot(practitionerId, at("11:00"), at("12:00")));
        proAvailabilityService.generateAvailabilities(practitionerId);
    }

    @Test
    void bookingAnAvailabilityCreatesTheAppointmentAndRemovesOnlyThatAvailability() throws Exception {
        book(practitionerId, patientId, "11:15", "11:30")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.practitionerId").value(practitionerId))
                .andExpect(jsonPath("$.patientId").value(patientId))
                .andExpect(jsonPath("$.startDate").value("2020-02-05T11:15:00"))
                .andExpect(jsonPath("$.endDate").value("2020-02-05T11:30:00"));

        List<Appointment> appointments = appointmentRepository.findByPractitionerId(practitionerId);
        assertEquals(1, appointments.size());
        assertEquals(patientId, appointments.get(0).getPatientId());
        assertEquals(at("11:15"), appointments.get(0).getStartDate());
        assertEquals(at("11:30"), appointments.get(0).getEndDate());
        assertEquals(List.of("11:00-11:15", "11:30-11:45", "11:45-12:00"), storedAvailabilities());
    }

    @Test
    void bookedAppointmentIsListedWithTheSameFields() throws Exception {
        book(practitionerId, patientId, "11:15", "11:30").andExpect(status().isCreated());

        mockMvc.perform(get("/appointments/" + practitionerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].practitionerId").value(practitionerId))
                .andExpect(jsonPath("$[0].patientId").value(patientId))
                .andExpect(jsonPath("$[0].startDate").value("2020-02-05T11:15:00"))
                .andExpect(jsonPath("$[0].endDate").value("2020-02-05T11:30:00"))
                .andExpect(jsonPath("$[0].length()").value(5));

        // The database is shared with the other tests: only this practitioner's appointments are checked
        String allAppointments = mockMvc.perform(get("/appointments"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> ofThisPractitioner = JsonPath.<List<Map<String, Object>>>read(allAppointments, "$")
                .stream()
                .filter(appointment -> practitionerId.equals(appointment.get("practitionerId")))
                .toList();
        assertEquals(1, ofThisPractitioner.size());
        assertEquals(patientId, ofThisPractitioner.get(0).get("patientId"));
        assertEquals("2020-02-05T11:15:00", ofThisPractitioner.get(0).get("startDate"));
        assertEquals("2020-02-05T11:30:00", ofThisPractitioner.get(0).get("endDate"));
    }

    // --- no matching availability: 409, nothing changes ---

    @Test
    void startNotMatchingAnAvailabilityIsRefused() throws Exception {
        assertRefusedWithConflict(practitionerId, "11:20", "11:35");
    }

    @Test
    void endNotMatchingAnAvailabilityIsRefused() throws Exception {
        assertRefusedWithConflict(practitionerId, "11:15", "11:45");
    }

    @Test
    void availabilityOfAnotherPractitionerCannotBeBooked() throws Exception {
        Integer otherPractitionerId = practitionerRepository.save(entityFactory.createPractitioner()).getId();

        assertRefusedWithConflict(otherPractitionerId, "11:15", "11:30");
    }

    @Test
    void anAvailabilityCannotBeBookedTwice() throws Exception {
        book(practitionerId, patientId, "11:15", "11:30").andExpect(status().isCreated());

        book(practitionerId, patientId, "11:15", "11:30")
                .andExpect(status().isConflict());

        assertEquals(1, appointmentRepository.findByPractitionerId(practitionerId).size());
    }

    // --- invalid requests ---

    @Test
    void unknownPatientIsNotFound() throws Exception {
        book(practitionerId, -1, "11:15", "11:30")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        assertEquals(List.of(), appointmentRepository.findByPractitionerId(practitionerId));
        assertEquals(List.of("11:00-11:15", "11:15-11:30", "11:30-11:45", "11:45-12:00"), storedAvailabilities());
    }

    @Test
    void missingFieldIsABadRequest() throws Exception {
        String withoutPatient = """
                {"practitionerId": %s, "startDate": "%s", "endDate": "%s"}
                """.formatted(practitionerId, at("11:15"), at("11:30"));

        mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(withoutPatient))
                .andExpect(status().isBadRequest());

        assertEquals(List.of(), appointmentRepository.findByPractitionerId(practitionerId));
    }

    // --- helpers ---

    private ResultActions book(Integer practitioner, Integer patient, String start, String end) throws Exception {
        String body = """
                {"practitionerId": %s, "patientId": %s, "startDate": "%s", "endDate": "%s"}
                """.formatted(practitioner, patient, at(start), at(end));
        return mockMvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void assertRefusedWithConflict(Integer practitioner, String start, String end) throws Exception {
        book(practitioner, patientId, start, end)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertEquals(List.of(), appointmentRepository.findByPractitionerId(practitioner));
        assertEquals(List.of("11:00-11:15", "11:15-11:30", "11:30-11:45", "11:45-12:00"), storedAvailabilities());
    }

    private List<String> storedAvailabilities() {
        return proAvailabilityService.findByPractitionerId(practitionerId).stream()
                .sorted(Comparator.comparing(Availability::getStartDate))
                .map(a -> a.getStartDate().format(TIME) + "-" + a.getEndDate().format(TIME))
                .toList();
    }

    private static LocalDateTime at(String time) {
        String[] parts = time.split(":");
        return DAY.withHour(Integer.parseInt(parts[0])).withMinute(Integer.parseInt(parts[1]));
    }
}

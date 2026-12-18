package com.maiia.pro.controller;

import com.maiia.pro.entity.Patient;
import com.maiia.pro.entity.Practitioner;
import com.maiia.pro.repository.PatientRepository;
import com.maiia.pro.repository.PractitionerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * JSON of GET /patients and GET /practitioners, which the client reads to fill its forms.
 * The database is shared with other test classes, so each entry is looked up by its id.
 */
@SpringBootTest
class ProReferenceDataControllerTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private PractitionerRepository practitionerRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void patientsAreListedWithTheirFields() throws Exception {
        Integer id = patientRepository.save(Patient.builder()
                .firstName("Jeanne").lastName("Martin").birthDate(LocalDate.of(1990, 4, 12)).build()).getId();
        String patient = "$[?(@.id == " + id + ")]";

        mockMvc.perform(get("/patients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(patient + ".firstName").value("Jeanne"))
                .andExpect(jsonPath(patient + ".lastName").value("Martin"))
                .andExpect(jsonPath(patient + ".birthDate").value("1990-04-12"))
                .andExpect(jsonPath("$[0].length()").value(4));
    }

    @Test
    void practitionersAreListedWithTheirFields() throws Exception {
        Integer id = practitionerRepository.save(Practitioner.builder()
                .firstName("Paul").lastName("Durand").speciality("Cardiology").build()).getId();
        String practitioner = "$[?(@.id == " + id + ")]";

        mockMvc.perform(get("/practitioners"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(practitioner + ".firstName").value("Paul"))
                .andExpect(jsonPath(practitioner + ".lastName").value("Durand"))
                .andExpect(jsonPath(practitioner + ".speciality").value("Cardiology"))
                .andExpect(jsonPath("$[0].length()").value(4));
    }
}

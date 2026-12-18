package com.maiia.pro.service;

import com.maiia.pro.EntityFactory;
import com.maiia.pro.entity.Patient;
import com.maiia.pro.entity.Practitioner;
import com.maiia.pro.repository.PatientRepository;
import com.maiia.pro.repository.PractitionerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class ProReferenceDataServiceTest {

    private final EntityFactory entityFactory = new EntityFactory();

    @Autowired
    private ProPractitionerService proPractitionerService;
    @Autowired
    private ProPatientService proPatientService;
    @Autowired
    private PractitionerRepository practitionerRepository;
    @Autowired
    private PatientRepository patientRepository;

    @Test
    void findsPractitionerById() {
        Practitioner saved = practitionerRepository.save(entityFactory.createPractitioner());

        assertEquals(saved.getLastName(), proPractitionerService.find(saved.getId()).getLastName());
    }

    @Test
    void findsPatientById() {
        Patient saved = patientRepository.save(Patient.builder().firstName("Jane").lastName("Doe").build());

        assertEquals("Doe", proPatientService.find(saved.getId()).getLastName());
    }
}

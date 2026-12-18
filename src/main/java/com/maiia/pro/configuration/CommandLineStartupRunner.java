package com.maiia.pro.configuration;

import com.maiia.pro.entity.Patient;
import com.maiia.pro.entity.Practitioner;
import com.maiia.pro.entity.TimeSlot;
import com.maiia.pro.repository.PatientRepository;
import com.maiia.pro.repository.PractitionerRepository;
import com.maiia.pro.repository.TimeSlotRepository;
import com.maiia.pro.service.ProAvailabilityService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Demo data loaded at startup: 5 patients and 5 practitioners with time slots in February 2021,
 * whose availabilities are then generated.
 */
@Configuration
@RequiredArgsConstructor
public class CommandLineStartupRunner implements CommandLineRunner {

    private final Logger log = LoggerFactory.getLogger(CommandLineStartupRunner.class);

    private final PatientRepository patientRepository;
    private final PractitionerRepository practitionerRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final ProAvailabilityService proAvailabilityService;

    @Override
    public void run(String... args) {
        for (int i = 1; i <= 5; i++) {
            String speciality ="orthodontist";
            patientRepository.save(Patient.builder().firstName("patient_" + i).lastName("maiia").build());
            Practitioner practitioner = practitionerRepository.save(Practitioner.builder().firstName("practitioner" + i).lastName("maiia").build());
            TimeSlot timeSlot1 = TimeSlot.builder().startDate(LocalDateTime.of(2021, 2, 8, 8, 0))
                    .endDate(LocalDateTime.of(2021, 2, 8, 12, 0)).practitionerId(practitioner.getId()).build();
            TimeSlot timeSlot2 = TimeSlot.builder().startDate(LocalDateTime.of(2021, 2, 8, 14, 0))
                    .endDate(LocalDateTime.of(2021, 2, 8, 17, 0)).practitionerId(practitioner.getId()).build();
            TimeSlot timeSlot3 = TimeSlot.builder().startDate(LocalDateTime.of(2021, 2, 9, 9, 0))
                    .endDate(LocalDateTime.of(2021, 2, 9, 17, 0)).practitionerId(practitioner.getId()).build();
            List<TimeSlot> timeSlotList = new ArrayList<>(Arrays.asList(timeSlot1, timeSlot2, timeSlot3));
            if (i % 2 == 0) {
                TimeSlot timeSlot4 = TimeSlot.builder().startDate(LocalDateTime.of(2021, 2, 10, 9, 0))
                        .endDate(LocalDateTime.of(2021, 2, 10, 16, 0)).practitionerId(practitioner.getId()).build();
                timeSlotList.add(timeSlot4);
                speciality="general practitioner";
            }
            if (i == 3) {
                TimeSlot timeSlot5 = TimeSlot.builder().startDate(LocalDateTime.of(2021, 2, 11, 11, 0))
                        .endDate(LocalDateTime.of(2021, 2, 11, 18, 0)).practitionerId(practitioner.getId()).build();
                timeSlotList.add(timeSlot5);
                speciality="dentist";
            }
            practitioner.setSpeciality(speciality);
            practitioner = practitionerRepository.save(practitioner);
            timeSlotRepository.saveAll(timeSlotList);

            proAvailabilityService.generateAvailabilities(practitioner.getId());
        }
        log.info("------------------created patients---------------- " + patientRepository.findAll());
        log.info("------------------created practitioners---------------- " + practitionerRepository.findAll());
        log.info("------------------created timeSlots---------------- " + timeSlotRepository.findAll());
    }
}

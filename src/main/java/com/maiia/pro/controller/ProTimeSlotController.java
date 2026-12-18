package com.maiia.pro.controller;

import com.maiia.pro.dto.TimeSlotResponse;
import com.maiia.pro.entity.TimeSlot;
import com.maiia.pro.service.ProTimeSlotService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@CrossOrigin
@RestController
@RequestMapping(value = "/timeslots", produces = MediaType.APPLICATION_JSON_VALUE)
public class ProTimeSlotController {
    @Autowired
    private ProTimeSlotService proTimeSlotService;

    @Operation(summary = "Get time slots, optionally of one practitioner")
    @GetMapping
    public List<TimeSlotResponse> getTimeSlots(@RequestParam(required = false) final Integer practitionerId) {
        List<TimeSlot> timeSlots = practitionerId == null
                ? proTimeSlotService.findAll()
                : proTimeSlotService.findByPractitionerId(practitionerId);
        return timeSlots.stream().map(TimeSlotResponse::from).toList();
    }
}

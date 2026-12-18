package com.maiia.pro.controller;

import com.maiia.pro.dto.AvailabilityResponse;
import com.maiia.pro.service.ProAvailabilityService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin
@RestController
@RequestMapping(value = "/availabilities", produces = MediaType.APPLICATION_JSON_VALUE)
public class ProAvailabilityController {
    @Autowired
    private ProAvailabilityService proAvailabilityService;

    @Operation(summary = "Get availabilities by practitionerId")
    @GetMapping
    public List<AvailabilityResponse> getAvailabilities(@RequestParam final Integer practitionerId) {
        return proAvailabilityService.findByPractitionerId(practitionerId).stream().map(AvailabilityResponse::from).toList();
    }
}

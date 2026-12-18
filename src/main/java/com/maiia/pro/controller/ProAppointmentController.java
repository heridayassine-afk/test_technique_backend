package com.maiia.pro.controller;

import com.maiia.pro.dto.AppointmentRequest;
import com.maiia.pro.dto.AppointmentResponse;
import com.maiia.pro.service.ProAppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin
@RestController
@RequestMapping(value = "/appointments", produces = MediaType.APPLICATION_JSON_VALUE)
public class ProAppointmentController {
    @Autowired
    private ProAppointmentService proAppointmentService;

    @Operation(summary = "Get appointments by practitionerId")
    @GetMapping("/{practitionerId}")
    public List<AppointmentResponse> getAppointmentsByPractitioner(@PathVariable final Integer practitionerId) {
        return proAppointmentService.findByPractitionerId(practitionerId).stream().map(AppointmentResponse::from).toList();
    }

    @Operation(summary = "Get all appointments")
    @GetMapping
    public List<AppointmentResponse> getAppointments() {
        return proAppointmentService.findAll().stream().map(AppointmentResponse::from).toList();
    }

    @Operation(summary = "Book an appointment on an availability of the practitioner")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse createAppointment(@Valid @RequestBody final AppointmentRequest request) {
        return AppointmentResponse.from(proAppointmentService.book(request));
    }
}

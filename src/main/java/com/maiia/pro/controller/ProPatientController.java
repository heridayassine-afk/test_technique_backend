package com.maiia.pro.controller;

import com.maiia.pro.dto.PatientResponse;
import com.maiia.pro.service.ProPatientService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@CrossOrigin
@RestController
@RequestMapping(value = "/patients", produces = MediaType.APPLICATION_JSON_VALUE)
public class ProPatientController {
    @Autowired
    private ProPatientService proPatientService;

    @Operation(summary = "Get patients")
    @GetMapping
    public List<PatientResponse> getPatients() {
        return proPatientService.findAll().stream().map(PatientResponse::from).toList();
    }
}

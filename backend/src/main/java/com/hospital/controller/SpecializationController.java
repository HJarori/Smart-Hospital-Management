package com.hospital.controller;

import com.hospital.dto.SpecializationDto;
import com.hospital.services.SpecializationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/specializations")
@CrossOrigin(origins = "*")
public class SpecializationController {

    @Autowired
    private SpecializationService specializationService;

    @PostMapping
    public ResponseEntity<SpecializationDto> createSpecialization(@Valid @RequestBody SpecializationDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(specializationService.createSpecialization(dto));
    }

    @GetMapping
    public ResponseEntity<List<SpecializationDto>> getAllSpecializations() {
        return ResponseEntity.ok(specializationService.getAllSpecializations());
    }
}

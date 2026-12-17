package com.hospital.controller;

import com.hospital.dto.DoctorRequestDto;
import com.hospital.dto.DoctorResponseDto;
import com.hospital.services.DoctorService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
@CrossOrigin(origins = "*")
public class DoctorController {

    @Autowired
    private DoctorService doctorService;

    @PostMapping
    public ResponseEntity<DoctorResponseDto> registerDoctor(@Valid @RequestBody DoctorRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(doctorService.registerDoctor(dto));
    }

    @GetMapping
    public ResponseEntity<List<DoctorResponseDto>> getDoctors(
            @RequestParam(required = false) Boolean available) {
        return ResponseEntity.ok(doctorService.getDoctors(available));
    }

    @PutMapping("/{id}/availability")
    public ResponseEntity<DoctorResponseDto> updateAvailability(
            @PathVariable Long id,
            @RequestParam boolean available) {
        return ResponseEntity.ok(doctorService.updateAvailability(id, available));
    }
}

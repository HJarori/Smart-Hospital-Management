package com.hospital.controller;

import com.hospital.dto.AppointmentRequestDto;
import com.hospital.dto.AppointmentResponseDto;
import com.hospital.dto.AppointmentStatusDto;
import com.hospital.services.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@CrossOrigin(origins = "*")
public class AppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    @PostMapping
    public ResponseEntity<AppointmentResponseDto> bookAppointment(@Valid @RequestBody AppointmentRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.bookAppointment(dto));
    }

    @GetMapping
    public ResponseEntity<List<AppointmentResponseDto>> getAllAppointments() {
        return ResponseEntity.ok(appointmentService.getAllAppointments());
    }

    @GetMapping("/queue")
    public ResponseEntity<List<AppointmentResponseDto>> getPriorityQueue(
            @RequestParam(required = false) Long doctorId) {
        return ResponseEntity.ok(appointmentService.getPriorityQueue(doctorId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AppointmentResponseDto> getAppointmentById(@PathVariable Long id) {
        return ResponseEntity.ok(appointmentService.getAppointmentById(id));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<AppointmentResponseDto> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentStatusDto dto) {
        return ResponseEntity.ok(appointmentService.updateStatus(id, dto.getStatus()));
    }
}

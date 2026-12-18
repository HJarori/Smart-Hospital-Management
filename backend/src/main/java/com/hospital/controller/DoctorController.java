package com.hospital.controller;

import com.hospital.dto.DoctorRequestDto;
import com.hospital.dto.DoctorResponseDto;
import com.hospital.dto.DoctorSlotStatusDto;
import com.hospital.dto.DoctorSlotsUpdateDto;
import com.hospital.entity.Role;
import com.hospital.exception.ForbiddenException;
import com.hospital.security.AuthInterceptor;
import com.hospital.security.AuthSession;
import com.hospital.security.RequireRole;
import com.hospital.services.DoctorService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
@CrossOrigin(origins = "*")
public class DoctorController {

    @Autowired
    private DoctorService doctorService;

    @PostMapping
    @RequireRole({Role.ADMIN})
    public ResponseEntity<DoctorResponseDto> registerDoctor(@Valid @RequestBody DoctorRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(doctorService.registerDoctor(dto));
    }

    @GetMapping
    @RequireRole({Role.ADMIN, Role.DOCTOR, Role.PATIENT})
    public ResponseEntity<List<DoctorResponseDto>> getDoctors(
            @RequestParam(required = false) Boolean available,
            HttpServletRequest request) {
        AuthSession session = (AuthSession) request.getAttribute(AuthInterceptor.SESSION_ATTR);
        Boolean effectiveAvailable = session.getRole() == Role.PATIENT ? Boolean.TRUE : available;
        return ResponseEntity.ok(doctorService.getDoctors(effectiveAvailable));
    }

    @GetMapping("/{id}")
    @RequireRole({Role.ADMIN, Role.DOCTOR, Role.PATIENT})
    public ResponseEntity<DoctorResponseDto> getDoctorById(@PathVariable Long id) {
        return ResponseEntity.ok(doctorService.getDoctorById(id));
    }

    @GetMapping("/{id}/slots")
    @RequireRole({Role.ADMIN, Role.DOCTOR, Role.PATIENT})
    public ResponseEntity<List<DoctorSlotStatusDto>> getDoctorSlots(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(doctorService.getDoctorSlotsForDate(id, date));
    }

    @PutMapping("/{id}/availability")
    @RequireRole({Role.DOCTOR, Role.ADMIN})
    public ResponseEntity<DoctorResponseDto> updateAvailability(
            @PathVariable Long id,
            @RequestParam boolean available,
            HttpServletRequest request) {
        AuthSession session = (AuthSession) request.getAttribute(AuthInterceptor.SESSION_ATTR);
        if (session.getRole() == Role.DOCTOR && !session.getUserId().equals(id)) {
            throw new ForbiddenException("Doctors can only update their own availability");
        }
        return ResponseEntity.ok(doctorService.updateAvailability(id, available));
    }

    @PutMapping("/{id}/slots")
    @RequireRole({Role.DOCTOR, Role.ADMIN})
    public ResponseEntity<DoctorResponseDto> updateSlots(
            @PathVariable Long id,
            @Valid @RequestBody DoctorSlotsUpdateDto dto,
            HttpServletRequest request) {
        AuthSession session = (AuthSession) request.getAttribute(AuthInterceptor.SESSION_ATTR);
        if (session.getRole() == Role.DOCTOR && !session.getUserId().equals(id)) {
            throw new ForbiddenException("Doctors can only update their own time slots");
        }
        return ResponseEntity.ok(doctorService.updateSlots(id, dto.getAvailableSlots()));
    }
}

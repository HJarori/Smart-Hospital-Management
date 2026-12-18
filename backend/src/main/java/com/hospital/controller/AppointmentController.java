package com.hospital.controller;

import com.hospital.dto.AppointmentCompletionDto;
import com.hospital.dto.AppointmentRequestDto;
import com.hospital.dto.AppointmentResponseDto;
import com.hospital.dto.AppointmentStatusDto;
import com.hospital.entity.Role;
import com.hospital.exception.ForbiddenException;
import com.hospital.security.AuthInterceptor;
import com.hospital.security.AuthSession;
import com.hospital.security.RequireRole;
import com.hospital.services.AppointmentService;
import jakarta.servlet.http.HttpServletRequest;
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
    @RequireRole({Role.PATIENT, Role.ADMIN})
    public ResponseEntity<AppointmentResponseDto> bookAppointment(
            @Valid @RequestBody AppointmentRequestDto dto,
            HttpServletRequest request) {
        AuthSession session = (AuthSession) request.getAttribute(AuthInterceptor.SESSION_ATTR);
        if (session.getRole() == Role.PATIENT) {
            dto.setPatientId(session.getUserId());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.bookAppointment(dto));
    }

    @GetMapping
    @RequireRole({Role.ADMIN})
    public ResponseEntity<List<AppointmentResponseDto>> getAllAppointments() {
        return ResponseEntity.ok(appointmentService.getAllAppointments());
    }

    @GetMapping("/my")
    @RequireRole({Role.PATIENT, Role.DOCTOR})
    public ResponseEntity<List<AppointmentResponseDto>> getMyAppointments(HttpServletRequest request) {
        AuthSession session = (AuthSession) request.getAttribute(AuthInterceptor.SESSION_ATTR);
        if (session.getRole() == Role.PATIENT) {
            return ResponseEntity.ok(appointmentService.getAppointmentsForPatient(session.getUserId()));
        }
        return ResponseEntity.ok(appointmentService.getAppointmentsForDoctor(session.getUserId()));
    }

    @GetMapping("/queue")
    @RequireRole({Role.ADMIN})
    public ResponseEntity<List<AppointmentResponseDto>> getPriorityQueue(
            @RequestParam(required = false) Long doctorId) {
        return ResponseEntity.ok(appointmentService.getPriorityQueue(doctorId));
    }

    @GetMapping("/{id}")
    @RequireRole({Role.ADMIN, Role.DOCTOR, Role.PATIENT})
    public ResponseEntity<AppointmentResponseDto> getAppointmentById(
            @PathVariable Long id,
            HttpServletRequest request) {
        AppointmentResponseDto appt = appointmentService.getAppointmentById(id);
        AuthSession session = (AuthSession) request.getAttribute(AuthInterceptor.SESSION_ATTR);
        if (session.getRole() == Role.PATIENT && !appt.getPatientId().equals(session.getUserId())) {
            throw new ForbiddenException("You can only view your own appointments");
        }
        if (session.getRole() == Role.DOCTOR && !appt.getDoctorId().equals(session.getUserId())) {
            throw new ForbiddenException("You can only view your own appointments");
        }
        return ResponseEntity.ok(appt);
    }

    @PutMapping("/{id}/status")
    @RequireRole({Role.ADMIN})
    public ResponseEntity<AppointmentResponseDto> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentStatusDto dto) {
        return ResponseEntity.ok(appointmentService.updateStatus(id, dto.getStatus()));
    }

    @PutMapping("/{id}/completion")
    @RequireRole({Role.ADMIN})
    public ResponseEntity<AppointmentResponseDto> updateCompletion(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentCompletionDto dto) {
        return ResponseEntity.ok(appointmentService.updateCompletion(id, dto.getCompleted()));
    }
}

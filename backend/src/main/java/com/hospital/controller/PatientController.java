package com.hospital.controller;

import com.hospital.dto.PatientDto;
import com.hospital.entity.Role;
import com.hospital.exception.ForbiddenException;
import com.hospital.security.AuthInterceptor;
import com.hospital.security.AuthSession;
import com.hospital.security.RequireRole;
import com.hospital.services.PatientService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
@CrossOrigin(origins = "*")
public class PatientController {

    @Autowired
    private PatientService patientService;

    @PostMapping
    @RequireRole({Role.ADMIN})
    public ResponseEntity<PatientDto> registerPatient(@Valid @RequestBody PatientDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientService.registerPatient(dto));
    }

    @GetMapping
    @RequireRole({Role.ADMIN})
    public ResponseEntity<List<PatientDto>> getAllPatients() {
        return ResponseEntity.ok(patientService.getAllPatients());
    }

    @GetMapping("/{id}")
    @RequireRole({Role.ADMIN, Role.PATIENT})
    public ResponseEntity<PatientDto> getPatientById(@PathVariable Long id, HttpServletRequest request) {
        AuthSession session = (AuthSession) request.getAttribute(AuthInterceptor.SESSION_ATTR);
        if (session.getRole() == Role.PATIENT && !session.getUserId().equals(id)) {
            throw new ForbiddenException("You can only view your own patient profile");
        }
        return ResponseEntity.ok(patientService.getPatientById(id));
    }
}

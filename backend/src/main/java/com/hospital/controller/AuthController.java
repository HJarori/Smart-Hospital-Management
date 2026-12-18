package com.hospital.controller;

import com.hospital.dto.AuthResponseDto;
import com.hospital.dto.LoginRequestDto;
import com.hospital.dto.PatientDto;
import com.hospital.entity.Role;
import com.hospital.security.AuthInterceptor;
import com.hospital.security.AuthSession;
import com.hospital.security.RequireRole;
import com.hospital.services.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDto> login(@Valid @RequestBody LoginRequestDto dto) {
        return ResponseEntity.ok(authService.login(dto));
    }

    @PostMapping("/register/patient")
    public ResponseEntity<AuthResponseDto> registerPatient(@Valid @RequestBody PatientDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registerPatient(dto));
    }

    @GetMapping("/me")
    @RequireRole({Role.PATIENT, Role.DOCTOR, Role.ADMIN})
    public ResponseEntity<AuthResponseDto> me(HttpServletRequest request) {
        AuthSession session = (AuthSession) request.getAttribute(AuthInterceptor.SESSION_ATTR);
        return ResponseEntity.ok(new AuthResponseDto(
                null,
                session.getUserId(),
                session.getRole(),
                session.getName(),
                session.getEmail()
        ));
    }
}

package com.hospital.services;

import com.hospital.dto.AuthResponseDto;
import com.hospital.dto.LoginRequestDto;
import com.hospital.dto.PatientDto;
import com.hospital.entity.Admin;
import com.hospital.entity.Doctor;
import com.hospital.entity.Patient;
import com.hospital.entity.Role;
import com.hospital.exception.BadRequestException;
import com.hospital.exception.UnauthorizedException;
import com.hospital.repository.AdminRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.PatientRepository;
import com.hospital.security.AuthSession;
import com.hospital.security.AuthTokenService;
import com.hospital.security.PasswordUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private PatientService patientService;

    @Autowired
    private AuthTokenService authTokenService;

    public AuthResponseDto login(LoginRequestDto dto) {
        String identifier = dto.getIdentifier().trim();
        String password = dto.getPassword();

        AuthSession session;
        switch (dto.getRole()) {
            case ADMIN -> {
                Admin admin = adminRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase(identifier, identifier)
                        .orElseThrow(() -> new UnauthorizedException("Invalid admin ID or password"));
                if (!PasswordUtil.matches(password, admin.getPasswordHash())) {
                    throw new UnauthorizedException("Invalid admin ID or password");
                }
                session = new AuthSession(admin.getId(), Role.ADMIN, admin.getName(), admin.getEmail());
            }
            case DOCTOR -> {
                Doctor doctor = doctorRepository.findByEmailIgnoreCase(identifier)
                        .orElseThrow(() -> new UnauthorizedException("Invalid doctor email or password"));
                if (!PasswordUtil.matches(password, doctor.getPasswordHash())) {
                    throw new UnauthorizedException("Invalid doctor email or password");
                }
                session = new AuthSession(doctor.getId(), Role.DOCTOR, doctor.getName(), doctor.getEmail());
            }
            case PATIENT -> {
                Patient patient = patientRepository.findByEmailIgnoreCase(identifier)
                        .orElseThrow(() -> new UnauthorizedException("Invalid patient email or password"));
                if (!PasswordUtil.matches(password, patient.getPasswordHash())) {
                    throw new UnauthorizedException("Invalid patient email or password");
                }
                session = new AuthSession(patient.getId(), Role.PATIENT, patient.getName(), patient.getEmail());
            }
            default -> throw new BadRequestException("Unsupported login role");
        }

        String token = authTokenService.generateToken(session);
        return new AuthResponseDto(token, session.getUserId(), session.getRole(), session.getName(), session.getEmail());
    }

    public AuthResponseDto registerPatient(PatientDto dto) {
        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new BadRequestException("Password is required for patient registration");
        }
        PatientDto saved = patientService.registerPatient(dto);
        AuthSession session = new AuthSession(saved.getId(), Role.PATIENT, saved.getName(), saved.getEmail());
        String token = authTokenService.generateToken(session);
        return new AuthResponseDto(token, session.getUserId(), session.getRole(), session.getName(), session.getEmail());
    }
}

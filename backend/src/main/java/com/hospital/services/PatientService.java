package com.hospital.services;

import com.hospital.dto.PatientDto;
import com.hospital.entity.Patient;
import com.hospital.exception.BadRequestException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.PatientRepository;
import com.hospital.security.PasswordUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class PatientService {

    @Autowired
    private PatientRepository patientRepository;

    public PatientDto registerPatient(PatientDto dto) {
        String email = dto.getEmail().trim();
        if (patientRepository.existsByEmailIgnoreCase(email)) {
            throw new BadRequestException("Patient already registered with email: " + email);
        }

        Patient patient = toEntity(dto);
        String rawPassword = (dto.getPassword() != null && !dto.getPassword().isBlank())
                ? dto.getPassword()
                : "patient123";
        patient.setPasswordHash(PasswordUtil.hash(rawPassword));

        Patient saved = patientRepository.save(patient);
        return toDto(saved);
    }

    public List<PatientDto> getAllPatients() {
        List<Patient> patients = patientRepository.findAll();
        List<PatientDto> result = new ArrayList<>();
        for (Patient p : patients) {
            result.add(toDto(p));
        }
        return result;
    }

    public PatientDto getPatientById(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + id));
        return toDto(patient);
    }

    private Patient toEntity(PatientDto dto) {
        Patient patient = new Patient();
        patient.setName(dto.getName().trim());
        patient.setAge(dto.getAge());
        patient.setGender(dto.getGender().trim());
        patient.setPhone(dto.getPhone().trim());
        patient.setEmail(dto.getEmail().trim());
        return patient;
    }

    private PatientDto toDto(Patient patient) {
        PatientDto dto = new PatientDto();
        dto.setId(patient.getId());
        dto.setName(patient.getName());
        dto.setAge(patient.getAge());
        dto.setGender(patient.getGender());
        dto.setPhone(patient.getPhone());
        dto.setEmail(patient.getEmail());
        return dto;
    }
}

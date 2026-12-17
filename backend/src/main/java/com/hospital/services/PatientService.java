package com.hospital.services;

import com.hospital.dto.PatientDto;
import com.hospital.entity.Patient;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class PatientService {

    @Autowired
    private PatientRepository patientRepository;

    public PatientDto registerPatient(PatientDto dto) {
        Patient patient = toEntity(dto);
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

    // Simple manual DTO -> Entity conversion
    private Patient toEntity(PatientDto dto) {
        Patient patient = new Patient();
        patient.setName(dto.getName().trim());
        patient.setAge(dto.getAge());
        patient.setGender(dto.getGender().trim());
        patient.setPhone(dto.getPhone().trim());
        patient.setEmail(dto.getEmail());
        return patient;
    }

    // Simple manual Entity -> DTO conversion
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

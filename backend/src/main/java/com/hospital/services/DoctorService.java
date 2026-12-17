package com.hospital.services;

import com.hospital.dto.DoctorRequestDto;
import com.hospital.dto.DoctorResponseDto;
import com.hospital.entity.AppointmentStatus;
import com.hospital.entity.Doctor;
import com.hospital.entity.Specialization;
import com.hospital.exception.BadRequestException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.SpecializationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class DoctorService {

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private SpecializationRepository specializationRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    public DoctorResponseDto registerDoctor(DoctorRequestDto dto) {
        if (doctorRepository.existsByEmailIgnoreCase(dto.getEmail().trim())) {
            throw new BadRequestException("Doctor already registered with email: " + dto.getEmail());
        }

        Specialization specialization = resolveSpecialization(dto);

        Doctor doctor = new Doctor();
        doctor.setName(dto.getName().trim());
        doctor.setEmail(dto.getEmail().trim());
        doctor.setPhone(dto.getPhone().trim());
        doctor.setAvailable(dto.getAvailable() != null ? dto.getAvailable() : true);
        doctor.setSpecialization(specialization);

        Doctor saved = doctorRepository.save(doctor);
        return toDto(saved);
    }

    public List<DoctorResponseDto> getDoctors(Boolean availableOnly) {
        List<Doctor> doctors = Boolean.TRUE.equals(availableOnly)
                ? doctorRepository.findByAvailableTrue()
                : doctorRepository.findAll();

        List<DoctorResponseDto> result = new ArrayList<>();
        for (Doctor doctor : doctors) {
            result.add(toDto(doctor));
        }
        return result;
    }

    public DoctorResponseDto updateAvailability(Long doctorId, boolean available) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + doctorId));
        doctor.setAvailable(available);
        Doctor saved = doctorRepository.save(doctor);
        return toDto(saved);
    }

    private Specialization resolveSpecialization(DoctorRequestDto dto) {
        if (dto.getSpecializationId() != null) {
            return specializationRepository.findById(dto.getSpecializationId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Specialization not found with id: " + dto.getSpecializationId()));
        }

        if (dto.getSpecializationName() != null && !dto.getSpecializationName().isBlank()) {
            String name = dto.getSpecializationName().trim();
            return specializationRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> specializationRepository.save(new Specialization(name, null)));
        }

        throw new BadRequestException("Please provide specializationId or specializationName");
    }

    private DoctorResponseDto toDto(Doctor doctor) {
        DoctorResponseDto dto = new DoctorResponseDto();
        dto.setId(doctor.getId());
        dto.setName(doctor.getName());
        dto.setEmail(doctor.getEmail());
        dto.setPhone(doctor.getPhone());
        dto.setAvailable(doctor.isAvailable());
        dto.setSpecializationId(doctor.getSpecialization().getId());
        dto.setSpecializationName(doctor.getSpecialization().getName());
        dto.setWaitingCount(appointmentRepository.countByDoctorIdAndStatus(doctor.getId(), AppointmentStatus.WAITING));
        return dto;
    }
}

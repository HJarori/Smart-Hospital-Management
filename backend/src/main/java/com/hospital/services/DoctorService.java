package com.hospital.services;

import com.hospital.dto.DoctorRequestDto;
import com.hospital.dto.DoctorResponseDto;
import com.hospital.dto.DoctorSlotStatusDto;
import com.hospital.entity.Appointment;
import com.hospital.entity.AppointmentStatus;
import com.hospital.entity.Doctor;
import com.hospital.entity.Specialization;
import com.hospital.exception.BadRequestException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.SpecializationRepository;
import com.hospital.security.PasswordUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
public class DoctorService {

    private static final DateTimeFormatter SLOT_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FLEX_TIME_FORMAT = DateTimeFormatter.ofPattern("H:mm");
    private static final List<String> DEFAULT_SLOTS = List.of(
            "09:00", "09:30", "10:00", "10:30", "11:00", "11:30",
            "14:00", "14:30", "15:00", "15:30", "16:00", "16:30"
    );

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

        String rawPassword = (dto.getPassword() != null && !dto.getPassword().isBlank())
                ? dto.getPassword()
                : "doctor123";
        doctor.setPasswordHash(PasswordUtil.hash(rawPassword));
        doctor.setAvailableSlotList(normalizeSlots(dto.getAvailableSlots()));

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

    public DoctorResponseDto getDoctorById(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + doctorId));
        return toDto(doctor);
    }

    public DoctorResponseDto updateAvailability(Long doctorId, boolean available) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + doctorId));
        doctor.setAvailable(available);
        Doctor saved = doctorRepository.save(doctor);
        return toDto(saved);
    }

    public DoctorResponseDto updateSlots(Long doctorId, List<String> slots) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + doctorId));
        doctor.setAvailableSlotList(normalizeSlots(slots));
        Doctor saved = doctorRepository.save(doctor);
        return toDto(saved);
    }

    public List<DoctorSlotStatusDto> getDoctorSlotsForDate(Long doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + doctorId));
        LocalDate targetDate = date != null ? date : LocalDate.now();

        List<Appointment> existing = appointmentRepository
                .findByDoctorIdAndAppointmentDateAndStatusNot(doctorId, targetDate, AppointmentStatus.CANCELLED);
        Set<String> bookedTimes = new HashSet<>();
        for (Appointment appt : existing) {
            bookedTimes.add(appt.getAppointmentTime().format(SLOT_FORMAT));
        }

        List<DoctorSlotStatusDto> result = new ArrayList<>();
        for (String slot : doctor.getAvailableSlotList()) {
            result.add(new DoctorSlotStatusDto(slot, bookedTimes.contains(slot)));
        }
        return result;
    }

    private List<String> normalizeSlots(List<String> rawSlots) {
        if (rawSlots == null) {
            return DEFAULT_SLOTS;
        }
        Set<LocalTime> uniqueTimes = new TreeSet<>();
        for (String slot : rawSlots) {
            if (slot == null || slot.isBlank()) {
                continue;
            }
            uniqueTimes.add(parseSlotTime(slot.trim()));
        }
        if (uniqueTimes.isEmpty()) {
            throw new BadRequestException("Please provide at least one valid time slot (HH:mm)");
        }
        List<String> normalized = new ArrayList<>();
        for (LocalTime time : uniqueTimes) {
            normalized.add(time.format(SLOT_FORMAT));
        }
        return normalized;
    }

    private LocalTime parseSlotTime(String value) {
        try {
            return LocalTime.parse(value);
        } catch (DateTimeParseException ex) {
            try {
                return LocalTime.parse(value, FLEX_TIME_FORMAT);
            } catch (DateTimeParseException ex2) {
                throw new BadRequestException("Invalid time slot format: " + value + ". Expected HH:mm");
            }
        }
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
        dto.setAvailableSlots(doctor.getAvailableSlotList());
        return dto;
    }
}

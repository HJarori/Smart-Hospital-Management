package com.hospital.services;

import com.hospital.dto.AppointmentRequestDto;
import com.hospital.dto.AppointmentResponseDto;
import com.hospital.entity.Appointment;
import com.hospital.entity.AppointmentStatus;
import com.hospital.entity.Doctor;
import com.hospital.entity.Patient;
import com.hospital.exception.BadRequestException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class AppointmentService {

    private static final DateTimeFormatter SLOT_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    public AppointmentResponseDto bookAppointment(AppointmentRequestDto dto) {
        if (dto.getPatientId() == null) {
            throw new BadRequestException("Patient ID is required");
        }

        if (dto.getAppointmentDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Appointment date cannot be before today's date");
        }

        Patient patient = patientRepository.findById(dto.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + dto.getPatientId()));

        Doctor doctor = doctorRepository.findById(dto.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + dto.getDoctorId()));

        if (!doctor.isAvailable()) {
            throw new BadRequestException("Dr. " + doctor.getName() + " is currently not available");
        }

        String requestedSlot = dto.getAppointmentTime().format(SLOT_FORMAT);
        List<String> doctorSlots = doctor.getAvailableSlotList();
        if (!doctorSlots.contains(requestedSlot)) {
            throw new BadRequestException("Selected time slot (" + requestedSlot
                    + ") is not in Dr. " + doctor.getName() + "'s available time slots");
        }

        // Prevent duplicate appointment slots for the same doctor, date, and time
        boolean slotTaken = appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
                doctor.getId(),
                dto.getAppointmentDate(),
                dto.getAppointmentTime(),
                AppointmentStatus.CANCELLED
        );
        if (slotTaken) {
            throw new BadRequestException("This time slot is already booked for Dr. " + doctor.getName());
        }

        // Generate sequential token number for this doctor on this date
        int tokenNumber = appointmentRepository.countByDoctorIdAndAppointmentDate(
                doctor.getId(), dto.getAppointmentDate()) + 1;

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(dto.getAppointmentDate());
        appointment.setAppointmentTime(dto.getAppointmentTime());
        appointment.setTokenNumber(tokenNumber);
        appointment.setEmergency(dto.isEmergency());
        appointment.setStatus(AppointmentStatus.WAITING);
        appointment.setSymptoms(dto.getSymptoms());

        Appointment saved = appointmentRepository.save(appointment);
        return toDto(saved);
    }

    public AppointmentResponseDto getAppointmentById(Long id) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with id: " + id));
        return toDto(appointment);
    }

    public AppointmentResponseDto updateStatus(Long id, AppointmentStatus newStatus) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with id: " + id));
        appointment.setStatus(newStatus);
        Appointment saved = appointmentRepository.save(appointment);
        return toDto(saved);
    }

    public AppointmentResponseDto updateCompletion(Long id, boolean completed) {
        return updateStatus(id, completed ? AppointmentStatus.COMPLETED : AppointmentStatus.WAITING);
    }

    public List<AppointmentResponseDto> getPriorityQueue(Long doctorId) {
        return toDtoList(appointmentRepository.findPriorityQueue(doctorId));
    }

    public List<AppointmentResponseDto> getAllAppointments() {
        return toDtoList(appointmentRepository.findAllByOrderByAppointmentDateDescAppointmentTimeDescTokenNumberDesc());
    }

    public List<AppointmentResponseDto> getAppointmentsForPatient(Long patientId) {
        return toDtoList(appointmentRepository
                .findByPatientIdOrderByAppointmentDateDescAppointmentTimeDescTokenNumberDesc(patientId));
    }

    public List<AppointmentResponseDto> getAppointmentsForDoctor(Long doctorId) {
        return toDtoList(appointmentRepository
                .findByDoctorIdOrderByEmergencyDescAppointmentDateAscAppointmentTimeAscTokenNumberAsc(doctorId));
    }

    private List<AppointmentResponseDto> toDtoList(List<Appointment> appointments) {
        List<AppointmentResponseDto> result = new ArrayList<>();
        for (Appointment appointment : appointments) {
            result.add(toDto(appointment));
        }
        return result;
    }

    private AppointmentResponseDto toDto(Appointment appointment) {
        AppointmentResponseDto dto = new AppointmentResponseDto();
        dto.setId(appointment.getId());
        dto.setTokenNumber(appointment.getTokenNumber());
        dto.setAppointmentDate(appointment.getAppointmentDate());
        dto.setAppointmentTime(appointment.getAppointmentTime());
        dto.setEmergency(appointment.isEmergency());
        dto.setStatus(appointment.getStatus());
        dto.setSymptoms(appointment.getSymptoms());

        dto.setPatientId(appointment.getPatient().getId());
        dto.setPatientName(appointment.getPatient().getName());
        dto.setPatientPhone(appointment.getPatient().getPhone());

        dto.setDoctorId(appointment.getDoctor().getId());
        dto.setDoctorName(appointment.getDoctor().getName());
        dto.setSpecializationName(appointment.getDoctor().getSpecialization().getName());
        return dto;
    }
}

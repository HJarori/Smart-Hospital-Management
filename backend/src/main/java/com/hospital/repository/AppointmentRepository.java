package com.hospital.repository;

import com.hospital.entity.Appointment;
import com.hospital.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    boolean existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
            Long doctorId,
            LocalDate appointmentDate,
            LocalTime appointmentTime,
            AppointmentStatus status
    );

    int countByDoctorIdAndAppointmentDate(Long doctorId, LocalDate appointmentDate);

    long countByDoctorIdAndStatus(Long doctorId, AppointmentStatus status);

    @Query("SELECT a FROM Appointment a " +
           "WHERE a.status IN ('WAITING', 'IN_PROGRESS') " +
           "AND (:doctorId IS NULL OR a.doctor.id = :doctorId) " +
           "ORDER BY a.emergency DESC, a.appointmentDate ASC, a.appointmentTime ASC, a.tokenNumber ASC")
    List<Appointment> findPriorityQueue(@Param("doctorId") Long doctorId);

    List<Appointment> findByPatientIdOrderByAppointmentDateDescAppointmentTimeDescTokenNumberDesc(Long patientId);

    List<Appointment> findByDoctorIdOrderByEmergencyDescAppointmentDateAscAppointmentTimeAscTokenNumberAsc(Long doctorId);

    List<Appointment> findByDoctorIdAndAppointmentDateAndStatusNot(
            Long doctorId,
            LocalDate appointmentDate,
            AppointmentStatus status
    );

    List<Appointment> findAllByOrderByAppointmentDateDescAppointmentTimeDescTokenNumberDesc();
}

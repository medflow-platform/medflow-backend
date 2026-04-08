package com.medflow.appointmentservice.repository;

import com.medflow.appointmentservice.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByIdPatient(UUID idPatient);
    List<Appointment> findByIdDoctorAndStatusOrderByScheduledAtAsc(UUID idDoctor, String status);
    List<Appointment> findByIdDoctorAndScheduledAtBetween(UUID idDoctor, LocalDateTime start, LocalDateTime end);
    List<Appointment> findByScheduledAtBetween(LocalDateTime start, LocalDateTime end);
    boolean existsByIdPatient(UUID idPatient);
    boolean existsByIdPatientAndIdDoctor(UUID idPatient, UUID idDoctor);

    @Query("SELECT a.idPatient, MAX(a.scheduledAt), COUNT(a) FROM Appointment a WHERE a.idDoctor = :doctorId GROUP BY a.idPatient")
    List<Object[]> findPatientSummariesByDoctorId(@Param("doctorId") UUID doctorId);
}
package com.medflow.appointmentservice.repository;

import com.medflow.appointmentservice.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByIdPatient(UUID idPatient);
    boolean existsByIdPatient(UUID idPatient);
    boolean existsByIdPatientAndIdDoctor(UUID idPatient, UUID idDoctor);
}
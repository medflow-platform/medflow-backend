package com.medflow.appointmentservice.repository;

import com.medflow.appointmentservice.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    boolean existsByIdPatientAndIdDoctor(Long idPatient, Long idDoctor);
}
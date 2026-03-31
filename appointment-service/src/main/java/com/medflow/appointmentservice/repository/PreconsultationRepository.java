package com.medflow.appointmentservice.repository;

import com.medflow.appointmentservice.entity.Preconsultation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PreconsultationRepository extends JpaRepository<Preconsultation, Long> {
}
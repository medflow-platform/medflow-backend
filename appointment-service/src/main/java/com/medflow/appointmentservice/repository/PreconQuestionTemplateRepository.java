package com.medflow.appointmentservice.repository;

import com.medflow.appointmentservice.entity.PreconQuestionTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PreconQuestionTemplateRepository extends JpaRepository<PreconQuestionTemplate, Long> {
    List<PreconQuestionTemplate> findByDoctorId(UUID doctorId);
}
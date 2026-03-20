package com.medflow.medflow.repository;

import com.medflow.medflow.entity.LaboratoryProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
import java.util.Optional;

public interface LaboratoryProfileRepository extends JpaRepository<LaboratoryProfile, Long> {
    Optional<LaboratoryProfile> findByUserId(UUID userId);
}

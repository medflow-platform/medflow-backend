package com.medflow.medflow.repository;

import com.medflow.medflow.entity.InsuranceProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
import java.util.Optional;

public interface InsuranceProfileRepository extends JpaRepository<InsuranceProfile, Long> {
    Optional<InsuranceProfile> findByUserId(UUID userId);
}

package com.medflow.medflow.repository;

import com.medflow.medflow.entity.HospitalProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
import java.util.Optional;

public interface HospitalProfileRepository extends JpaRepository<HospitalProfile, Long> {
    Optional<HospitalProfile> findByUserId(UUID userId);
}

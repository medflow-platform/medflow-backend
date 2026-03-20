package com.medflow.medflow.repository;

import com.medflow.medflow.entity.DoctorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
import java.util.Optional;

public interface DoctorProfileRepository extends JpaRepository<DoctorProfile, Long> {
    Optional<DoctorProfile> findByUserId(UUID userId);
}

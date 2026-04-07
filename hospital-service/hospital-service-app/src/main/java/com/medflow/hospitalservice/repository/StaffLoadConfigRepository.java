package com.medflow.hospitalservice.repository;

import com.medflow.hospitalservice.entity.StaffLoadConfig;
import com.medflow.hospitalservice.entity.enums.StaffRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface StaffLoadConfigRepository extends JpaRepository<StaffLoadConfig, UUID> {
    Optional<StaffLoadConfig> findByRole(StaffRole role);
}

package com.medflow.userservice.repository;

import com.medflow.userservice.entity.HospitalProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface HospitalProfileRepository extends JpaRepository<HospitalProfile, UUID> {
}

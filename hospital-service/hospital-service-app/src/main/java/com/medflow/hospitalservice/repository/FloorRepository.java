package com.medflow.hospitalservice.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.medflow.hospitalservice.entity.Floor;

public interface FloorRepository extends JpaRepository<Floor, UUID>{
    List<Floor> findByHospitalId(UUID hospitalId);
}

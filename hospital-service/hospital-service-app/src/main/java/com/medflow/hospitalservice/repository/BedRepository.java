package com.medflow.hospitalservice.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.medflow.hospitalservice.entity.Bed;

public interface BedRepository extends JpaRepository<Bed, UUID> {
    
}

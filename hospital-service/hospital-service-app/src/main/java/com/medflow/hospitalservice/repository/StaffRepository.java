package com.medflow.hospitalservice.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.medflow.hospitalservice.entity.Staff;

public interface StaffRepository extends JpaRepository<Staff, UUID> {
    
}

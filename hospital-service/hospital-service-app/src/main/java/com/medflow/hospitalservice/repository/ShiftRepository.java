package com.medflow.hospitalservice.repository;

import com.medflow.hospitalservice.entity.Shift;
import com.medflow.hospitalservice.entity.enums.ShiftStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ShiftRepository extends JpaRepository<Shift, UUID> {
    boolean existsByStaffIdAndStatus(UUID staffId, ShiftStatus status);

    boolean existsByStaffId(UUID staffId);
}

package com.medflow.hospitalservice.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.medflow.hospitalservice.entity.Bed;

public interface BedRepository extends JpaRepository<Bed, UUID> {
    List<Bed> findByRoomId(UUID roomId);
}

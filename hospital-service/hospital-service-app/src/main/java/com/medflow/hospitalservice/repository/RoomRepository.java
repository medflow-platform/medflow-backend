package com.medflow.hospitalservice.repository;

import com.medflow.hospitalservice.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RoomRepository extends JpaRepository<Room, UUID> {
    List<Room> findByHospitalId(UUID hospitalId);

    List<Room> findByDepartmentId(UUID departmentId);

    List<Room> findByFloorId(UUID floorId);
}

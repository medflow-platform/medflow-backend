package com.medflow.hospitalservice.repository;

import com.medflow.hospitalservice.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findByHospitalId(Long hospitalId);
    List<Room> findByDepartmentId(Long departmentId);
}

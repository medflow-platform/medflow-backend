package com.medflow.hospitalservice.repository;

import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Floor;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.Staff;
import com.medflow.hospitalservice.entity.enums.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoomRepository extends JpaRepository<Room, UUID> {
    List<Room> findByHospital(Hospital hospital);

    List<Room> findByDepartment(Department department);

    List<Room> findByFloor(Floor floor);

    List<Room> findByAssignedStaff_Staff(Staff staff);

    @org.springframework.data.jpa.repository.Query("SELECT r FROM Room r JOIN r.assignedStaff rs WHERE rs.staff.id = :staffId")
    List<Room> findByAssignedStaff_StaffId(UUID staffId);

    long countByAssignedStaff_StaffAndStatusIn(Staff staff, List<RoomStatus> statuses);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(rs) FROM Room r JOIN r.assignedStaff rs WHERE r.id = :roomId AND rs.staff.role = :role")
    long countStaffByRoomIdAndRole(UUID roomId, com.medflow.hospitalservice.entity.enums.StaffRole role);

    // Hospital isolation methods
    List<Room> findByHospitalId(UUID hospitalId);

    Optional<Room> findByIdAndHospitalId(UUID id, UUID hospitalId);

    List<Room> findByFloorIdAndHospitalId(UUID floorId, UUID hospitalId);

    List<Room> findByDepartmentIdAndHospitalId(UUID departmentId, UUID hospitalId);

    long countByHospitalId(UUID hospitalId);

    // Occupancy + Department filtering for assignment workflows
    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT r FROM Room r " +
            "JOIN r.department d " +
            "JOIN r.hospital h " +
            "JOIN r.beds b " +
            "WHERE d.id = :departmentId " +
            "AND h.id = :hospitalId " +
            "AND b.status = 'OCCUPIED' " +
            "ORDER BY r.roomNumber ASC")
    List<Room> findOccupiedRoomsByDepartmentAndHospital(UUID departmentId, UUID hospitalId);

    // Smart Import methods
    boolean existsByRoomNumberAndFloorAndHospital(String roomNumber, Floor floor, Hospital hospital);
}

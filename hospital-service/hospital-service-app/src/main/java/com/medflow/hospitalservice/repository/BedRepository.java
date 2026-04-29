package com.medflow.hospitalservice.repository;

import com.medflow.hospitalservice.entity.Bed;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.enums.BedStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BedRepository extends JpaRepository<Bed, UUID> {
    List<Bed> findByRoom(Room room);

    List<Bed> findByRoom_HospitalId(UUID hospitalId);

    List<Bed> findByRoomIdAndRoom_HospitalId(UUID roomId, UUID hospitalId);

    Optional<Bed> findByIdAndRoom_HospitalId(UUID id, UUID hospitalId);

    long deleteByIdAndRoom_HospitalId(UUID id, UUID hospitalId);

    long countByRoom(Room room);

    long countByRoomIdAndStatus(UUID roomId, BedStatus status);

    long countByRoom_HospitalId(UUID hospitalId);

    long countByRoomAndIdNot(Room room, UUID id);

    long countByRoomIn(List<Room> rooms);

    long countByRoomInAndStatus(List<Room> rooms, BedStatus status);

    // Occupancy + Department filtering for nurse assignment workflows
    List<Bed> findByRoomAndStatus(Room room, BedStatus status);

    List<Bed> findByRoomIdAndStatus(UUID roomId, BedStatus status);

    // return all occupied beds in a department, 
    // ordered by room number and bed label 
    // for consistent display in assignment UIs
    @org.springframework.data.jpa.repository.Query("SELECT b FROM Bed b " +
            "JOIN b.room r " +
            "JOIN r.department d " +
            "JOIN r.hospital h " +
            "WHERE d.id = :departmentId " +
            "AND b.status = 'OCCUPIED' " +
            "AND h.id = :hospitalId " +
            "ORDER BY r.roomNumber ASC, b.label ASC")
    List<Bed> findOccupiedBedsByDepartmentAndHospital(UUID departmentId, UUID hospitalId);
}

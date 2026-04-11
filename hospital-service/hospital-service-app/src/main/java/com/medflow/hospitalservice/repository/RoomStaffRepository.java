package com.medflow.hospitalservice.repository;

import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.RoomStaff;
import com.medflow.hospitalservice.entity.RoomStaffId;
import com.medflow.hospitalservice.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoomStaffRepository extends JpaRepository<RoomStaff, RoomStaffId> {

    /**
     * Find all staff assigned to a specific room
     */
    List<RoomStaff> findByRoom(Room room);

    /**
     * Find all rooms assigned to a specific staff member
     */
    List<RoomStaff> findByStaff(Staff staff);

    /**
     * Find all staff assigned to a specific room by room ID
     */
    @Query("SELECT rs FROM RoomStaff rs WHERE rs.room.id = :roomId")
    List<RoomStaff> findByRoomId(@Param("roomId") UUID roomId);

    /**
     * Find all rooms assigned to a specific staff member by staff ID
     */
    @Query("SELECT rs FROM RoomStaff rs WHERE rs.staff.id = :staffId")
    List<RoomStaff> findByStaffId(@Param("staffId") UUID staffId);

    /**
     * Count the number of rooms assigned to a staff member
     */
    long countByStaffId(UUID staffId);

    /**
     * Count the number of staff assigned to a room
     */
    long countByRoomId(UUID roomId);

    /**
     * Delete all assignments for a specific room
     */
    long deleteByRoomId(UUID roomId);

    /**
     * Delete all assignments for a specific staff member
     */
    long deleteByStaffId(UUID staffId);

    /**
     * Check if a staff member is assigned to a specific room
     */
    boolean existsByRoomIdAndStaffId(UUID roomId, UUID staffId);

    /**
     * Find all room-staff assignments for rooms in a specific department
     */
    @Query("SELECT rs FROM RoomStaff rs WHERE rs.room.department.id = :departmentId")
    List<RoomStaff> findByDepartmentId(@Param("departmentId") UUID departmentId);

    /**
     * Get list of room IDs where staff member is assigned
     */
    @Query("SELECT rs.room.id FROM RoomStaff rs WHERE rs.staff.id = :staffId")
    List<UUID> findRoomIdsByStaffId(@Param("staffId") UUID staffId);
}

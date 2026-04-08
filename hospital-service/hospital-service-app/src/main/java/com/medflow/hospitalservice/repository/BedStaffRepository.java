package com.medflow.hospitalservice.repository;

import com.medflow.hospitalservice.entity.BedStaff;
import com.medflow.hospitalservice.entity.BedStaffId;
import com.medflow.hospitalservice.entity.Bed;
import com.medflow.hospitalservice.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BedStaffRepository extends JpaRepository<BedStaff, BedStaffId> {
    List<BedStaff> findByStaff(Staff staff);

    List<BedStaff> findByStaffId(UUID staffId);

    long deleteByStaffId(UUID staffId);

    List<BedStaff> findByStaffAndBed_RoomId(Staff staff, UUID roomId);

    boolean existsByStaffAndBed_RoomId(Staff staff, UUID roomId);

    boolean existsByBedAndStaff(Bed bed, Staff staff);

    void deleteByStaffAndBed_RoomId(Staff staff, UUID roomId);
}

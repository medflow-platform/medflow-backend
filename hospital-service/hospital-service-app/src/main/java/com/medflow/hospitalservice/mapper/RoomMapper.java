package com.medflow.hospitalservice.mapper;

import com.medflow.hospitalservice.dto.RoomRequest;
import com.medflow.hospitalservice.dto.RoomResponse;
import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Floor;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.enums.RoomStatus;


public class RoomMapper {

    public static Room toEntity(RoomRequest dto, Hospital hospital, Department department, Floor floor) {
        if (dto == null) {
            return null;
        }

        return Room.builder()
                .roomNumber(dto.getRoomNumber())
                .capacity(dto.getCapacity())
                .type(dto.getType())
                .status(dto.getStatus())
                .hospital(hospital)
                .department(department)
                .floor(floor)
                .build();
    }

    public static RoomResponse toResponse(Room entity) {
        if (entity == null) {
            return null;
        }

        // Calculate occupancy
        int occupiedBedCount = 0;
        if (entity.getBeds() != null) {
            occupiedBedCount = (int) entity.getBeds().stream()
                    .filter(b -> b.getStatus() == com.medflow.hospitalservice.entity.enums.BedStatus.OCCUPIED)
                    .count();
        }

        int capacity = entity.getCapacity() != null ? entity.getCapacity() : 0;
        int availableBeds = Math.max(0, capacity - occupiedBedCount);

        // Derive status
        RoomStatus status = entity.getStatus();
        if (status != RoomStatus.MAINTENANCE) {
            if (occupiedBedCount == 0) {
                status = RoomStatus.AVAILABLE;
            } else if (occupiedBedCount < capacity) {
                status = RoomStatus.PARTIALLY_OCCUPIED;
            } else {
                status = RoomStatus.FULL;
            }
        }

        return RoomResponse.builder()
                .id(entity.getId())
                .roomNumber(entity.getRoomNumber())
                .capacity(capacity)
                .type(entity.getType())
                .status(status)
                .occupiedBedCount(occupiedBedCount)
                .availableBeds(availableBeds)
                .departmentId(entity.getDepartment() != null ? entity.getDepartment().getId() : null)
                .floorId(entity.getFloor() != null ? entity.getFloor().getId() : null)
                .floorName(entity.getFloor() != null ? entity.getFloor().getName() : null)
                .hospitalId(entity.getHospital() != null ? entity.getHospital().getId() : null)
                .assignedStaff(entity.getAssignedStaff() != null 
                    ? entity.getAssignedStaff().stream()
                        .map(rs -> StaffMapper.toResponse(rs.getStaff()))
                        .collect(java.util.stream.Collectors.toList())
                    : java.util.Collections.emptyList())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

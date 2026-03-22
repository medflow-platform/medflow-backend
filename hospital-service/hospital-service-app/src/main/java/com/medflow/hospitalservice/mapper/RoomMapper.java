package com.medflow.hospitalservice.mapper;

import com.medflow.hospitalservice.dto.RoomRequest;
import com.medflow.hospitalservice.dto.RoomResponse;
import com.medflow.hospitalservice.entity.Room;

public class RoomMapper {

    public static Room toEntity(RoomRequest dto) {
        if (dto == null) return null;
        
        return Room.builder()
                .roomNumber(dto.getRoomNumber())
                .capacity(dto.getCapacity())
                .type(dto.getType())
                .status(dto.getStatus())
                .departmentId(dto.getDepartmentId())
                .floorId(dto.getFloorId())
                .hospitalId(dto.getHospitalId())
                .build();
    }

    public static RoomResponse toResponse(Room entity) {
        if (entity == null) return null;
        
        return RoomResponse.builder()
                .id(entity.getId())
                .roomNumber(entity.getRoomNumber())
                .capacity(entity.getCapacity())
                .type(entity.getType())
                .status(entity.getStatus())
                .departmentId(entity.getDepartmentId())
                .floorId(entity.getFloorId())
                .hospitalId(entity.getHospitalId())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

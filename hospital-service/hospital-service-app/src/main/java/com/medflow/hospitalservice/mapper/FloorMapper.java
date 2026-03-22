package com.medflow.hospitalservice.mapper;

import com.medflow.hospitalservice.dto.FloorRequest;
import com.medflow.hospitalservice.dto.FloorResponse;
import com.medflow.hospitalservice.entity.Floor;

public class FloorMapper {

    public static Floor toEntity(FloorRequest dto) {
        if (dto == null) return null;
        
        return Floor.builder()
                .hospitalId(dto.getHospitalId())
                .floorNumber(dto.getFloorNumber())
                .name(dto.getName())
                .build();
    }

    public static FloorResponse toResponse(Floor entity) {
        if (entity == null) return null;
        
        return FloorResponse.builder()
                .id(entity.getId())
                .hospitalId(entity.getHospitalId())
                .floorNumber(entity.getFloorNumber())
                .name(entity.getName())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

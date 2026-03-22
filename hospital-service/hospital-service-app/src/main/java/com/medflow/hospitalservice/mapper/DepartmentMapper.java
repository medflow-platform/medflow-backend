package com.medflow.hospitalservice.mapper;

import com.medflow.hospitalservice.dto.DepartmentRequest;
import com.medflow.hospitalservice.dto.DepartmentResponse;
import com.medflow.hospitalservice.entity.Department;

public class DepartmentMapper {

    public static Department toEntity(DepartmentRequest dto) {
        if (dto == null) return null;
        
        return Department.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .status(dto.getStatus())
                .hospitalId(dto.getHospitalId())
                .build();
    }

    public static DepartmentResponse toResponse(Department entity) {
        if (entity == null) return null;
        
        return DepartmentResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .status(entity.getStatus())
                .hospitalId(entity.getHospitalId())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

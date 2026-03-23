package com.medflow.hospitalservice.mapper;

import com.medflow.hospitalservice.dto.DepartmentRequest;
import com.medflow.hospitalservice.dto.DepartmentResponse;
import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Hospital;

public class DepartmentMapper {

    public static Department toEntity(DepartmentRequest dto, Hospital hospital) {
        if (dto == null) {
            return null;
        }

        return Department.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .status(dto.getStatus())
                .hospital(hospital)
                .build();
    }

    public static DepartmentResponse toResponse(Department entity) {
        if (entity == null) {
            return null;
        }

        return DepartmentResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .status(entity.getStatus())
                .hospitalId(entity.getHospital() != null ? entity.getHospital().getId() : null)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

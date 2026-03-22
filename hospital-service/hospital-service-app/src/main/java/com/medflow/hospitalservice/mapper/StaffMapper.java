package com.medflow.hospitalservice.mapper;

import com.medflow.hospitalservice.dto.StaffRequest;
import com.medflow.hospitalservice.dto.StaffResponse;
import com.medflow.hospitalservice.entity.Staff;

public class StaffMapper {

    public static Staff toEntity(StaffRequest dto) {
        if (dto == null) return null;
        
        return Staff.builder()
                .userId(dto.getUserId())
                .hospitalId(dto.getHospitalId())
                .departmentId(dto.getDepartmentId())
                .role(dto.getRole())
                .employmentType(dto.getEmploymentType())
                .status(dto.getStatus())
                .build();
    }

    public static StaffResponse toResponse(Staff entity) {
        if (entity == null) return null;
        
        return StaffResponse.builder()
                .id(entity.getId())
                .userId(entity.getUserId())
                .hospitalId(entity.getHospitalId())
                .departmentId(entity.getDepartmentId())
                .role(entity.getRole())
                .employmentType(entity.getEmploymentType())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

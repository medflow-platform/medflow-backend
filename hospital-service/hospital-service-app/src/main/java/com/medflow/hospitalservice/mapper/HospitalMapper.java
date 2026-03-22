package com.medflow.hospitalservice.mapper;

import com.medflow.hospitalservice.dto.HospitalRequest;
import com.medflow.hospitalservice.dto.HospitalResponse;
import com.medflow.hospitalservice.entity.Hospital;

public class HospitalMapper {

    public static Hospital toEntity(HospitalRequest dto) {
        if (dto == null) return null;
        
        return Hospital.builder()
                .name(dto.getName())
                .address(dto.getAddress())
                .city(dto.getCity())
                .country(dto.getCountry())
                .phone(dto.getPhone())
                .email(dto.getEmail())
                .type(dto.getType())
                .status(dto.getStatus())
                .build();
    }

    public static HospitalResponse toResponse(Hospital entity) {
        if (entity == null) return null;
        
        return HospitalResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .address(entity.getAddress())
                .city(entity.getCity())
                .country(entity.getCountry())
                .phone(entity.getPhone())
                .email(entity.getEmail())
                .type(entity.getType())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

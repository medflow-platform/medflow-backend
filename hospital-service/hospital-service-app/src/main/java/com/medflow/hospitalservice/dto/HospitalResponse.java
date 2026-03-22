package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.HospitalStatus;
import com.medflow.hospitalservice.entity.enums.HospitalType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HospitalResponse {

    private UUID id;
    private String name;
    private String address;
    private String city;
    private String country;
    private String phone;
    private String email;
    private HospitalType type;
    private HospitalStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

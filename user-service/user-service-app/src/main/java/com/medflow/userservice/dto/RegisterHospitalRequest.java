package com.medflow.userservice.dto;

import com.medflow.userservice.entity.HospitalProfile.HospitalType;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class RegisterHospitalRequest extends BaseRegisterRequest {
    private String name;
    private String registrationNumber;
    private String address;
    private String phone;
    private String email;
    private HospitalType hospitalType;
    private Integer capacity;
}

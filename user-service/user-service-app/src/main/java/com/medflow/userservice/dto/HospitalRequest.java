package com.medflow.userservice.dto;

import com.medflow.userservice.entity.HospitalProfile;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@ToString(callSuper = true)
public class HospitalRequest extends BaseUserRequest {
    private String name;
    private String registrationNumber;
    private String address;
    private String phone;
    private HospitalProfile.HospitalType hospitalType;
    private Integer capacity;
}

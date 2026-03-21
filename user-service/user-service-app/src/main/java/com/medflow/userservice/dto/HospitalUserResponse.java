package com.medflow.userservice.dto;

import com.medflow.userservice.entity.HospitalProfile.HospitalType;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class HospitalUserResponse extends BaseUserResponse {
    private String name;
    private String registrationNumber;
    private String address;
    private String phone;
    private String email;
    private Boolean isverifiedByAdmin;
    private HospitalType type;
    private Integer capacity;
}

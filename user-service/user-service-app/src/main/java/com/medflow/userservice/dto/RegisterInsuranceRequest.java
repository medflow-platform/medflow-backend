package com.medflow.userservice.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class RegisterInsuranceRequest extends BaseRegisterRequest {
    private String companyName;
    private String registrationNumber;
    private String address;
    private String phone;
    private String email;
    private String coverageTypes;
    private String claimProcessDescription;
}

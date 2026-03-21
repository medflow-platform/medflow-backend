package com.medflow.userservice.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@ToString(callSuper = true)
public class InsuranceRequest extends BaseUserRequest {
    private String companyName;
    private String registrationNumber;
    private String address;
    private String phone;
    private String coverageTypes;
    private String claimProcessDescription;
}

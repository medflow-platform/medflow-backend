package com.medflow.userservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@ToString(callSuper = true)
public class InsuranceRequest extends BaseUserRequest {
    @NotBlank(message = "Company name is required", groups = {OnCreate.class, OnUpdate.class})
    private String companyName;

    @NotBlank(message = "Registration number is required", groups = {OnCreate.class, OnUpdate.class})
    private String registrationNumber;

    private String address;
    private String phone;

    @NotBlank(message = "Coverage types are required", groups = {OnCreate.class, OnUpdate.class})
    private String coverageTypes;
    private String claimProcessDescription;
}

package com.medflow.userservice.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@ToString(callSuper = true)
public class LaboratoryRequest extends BaseUserRequest {
    private String labName;
    private String registrationNumber;
    private String address;
    private String accreditation;
    private String openingHours;
    private String servicesOffered;
    private String supportedTests;
}

package com.medflow.userservice.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class LaboratoryUserResponse extends BaseUserResponse {
    private String labName;
    private String registrationNumber;
    private String address;
    private String accreditation;
    private String openingHours;
    private String servicesOffered;
    private String supportedTests;
    private Boolean isverifiedByAdmin;
}

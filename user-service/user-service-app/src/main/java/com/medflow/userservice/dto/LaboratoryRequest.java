package com.medflow.userservice.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@ToString(callSuper = true)
public class LaboratoryRequest extends BaseUserRequest {
    @NotBlank(message = "Laboratory name is required", groups = { OnCreate.class, OnUpdate.class })
    @JsonAlias({ "laboratoryName", "laboratory_name", "labname", "lab_name" })
    private String labName;

    @NotBlank(message = "Registration number is required", groups = { OnCreate.class, OnUpdate.class })
    @JsonAlias({ "registrationNo", "registration_no", "registrationnumber", "registration_number" })
    private String registrationNumber;

    @NotBlank(message = "Address is required", groups = { OnCreate.class, OnUpdate.class })
    private String address;

    private String accreditation;

    @JsonAlias({ "opening_hours", "openinghours" })
    private String openingHours;

    @NotBlank(message = "Supported tests is required", groups = { OnCreate.class, OnUpdate.class })
    @JsonAlias({ "supported_tests", "supportedtests" })
    private String supportedTests;
}

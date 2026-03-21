package com.medflow.userservice.dto;

import com.medflow.userservice.entity.HospitalProfile;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@ToString(callSuper = true)
public class HospitalRequest extends BaseUserRequest {
    @NotBlank(message = "Hospital name is required", groups = {OnCreate.class, OnUpdate.class})
    private String name;

    @NotBlank(message = "Registration number is required", groups = {OnCreate.class, OnUpdate.class})
    private String registrationNumber;

    private String address;
    private String phone;

    @NotNull(message = "Hospital type is required", groups = {OnCreate.class, OnUpdate.class})
    private HospitalProfile.HospitalType hospitalType;

    @NotNull(message = "Capacity is required", groups = {OnCreate.class, OnUpdate.class})
    @Min(value = 1, message = "Capacity must be at least 1", groups = {OnCreate.class, OnUpdate.class})
    private Integer capacity;
}

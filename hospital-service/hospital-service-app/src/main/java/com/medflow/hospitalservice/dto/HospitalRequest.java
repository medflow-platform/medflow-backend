package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.HospitalStatus;
import com.medflow.hospitalservice.entity.enums.HospitalType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HospitalRequest {

    @NotBlank(message = "Hospital name is required")
    private String name;

    private String address;
    private String city;
    private String country;
    private String phone;

    @Email(message = "Invalid email format")
    private String email;

    private HospitalType type;
    private HospitalStatus status;
}

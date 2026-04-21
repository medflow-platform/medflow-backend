package com.medflow.insuranceservice.dto;

import com.medflow.insuranceservice.entity.enums.CareType;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateClaimRequestDto {

    private String patientId;
    private String doctorId;
    private String patientName;
    private String patientEmail;
    private String patientPhone;

    private String insuranceCompany;

    private BigDecimal amount;
    private String description;

    private CareType careType;
    private String serviceCode;
    private String serviceName;
}
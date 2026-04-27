package com.medflow.insuranceservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InsuranceCompanyDto {

    private Long id;
    private String code;
    private String name;
    private String description;
    private String contactEmail;
    private String contactPhone;
    private String website;
    private String address;
    private Boolean active;
    private Integer slaProcessingDays;
    private BigDecimal defaultYearlyBudget;
    private String userId;
}
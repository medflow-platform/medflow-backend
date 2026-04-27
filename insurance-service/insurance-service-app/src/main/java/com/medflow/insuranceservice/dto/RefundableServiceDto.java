package com.medflow.insuranceservice.dto;

import com.medflow.insuranceservice.entity.enums.CareType;
import com.medflow.insuranceservice.entity.enums.RefundStrategy;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefundableServiceDto {

    private Long id;
    private Long insuranceCompanyId;
    private String insuranceCompanyCode;
    private String insuranceCompanyName;

    private String serviceCode;
    private String serviceName;
    private CareType careType;
    private RefundStrategy refundStrategy;
    private BigDecimal refundValue;
    private BigDecimal maxRefundAmount;
    private Boolean requiresDocument;
    private Boolean requiresHospitalValidation;
    private Boolean active;
    private String notes;
}
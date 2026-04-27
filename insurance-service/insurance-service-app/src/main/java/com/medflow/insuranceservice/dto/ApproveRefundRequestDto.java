package com.medflow.insuranceservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApproveRefundRequestDto {
    private BigDecimal refundAmount;
    private String agentNotes;
}

package com.medflow.insuranceservice.dto;

import com.medflow.insuranceservice.entity.enums.RegistrationStatus;
import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegistrationRequestDto {
    private Long id;
    private String patientId;
    private String patientName;
    private String insuranceCompany;
    private String insuranceCompanyName;
    private RegistrationStatus status;
    private LocalDateTime createdAt;
}

package com.medflow.userservice.service.integration.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffDefaultPasswordFlagUpdateRequest {
    private Boolean isUsingDefaultPassword;
}

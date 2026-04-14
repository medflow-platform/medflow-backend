package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.StaffRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffLoadConfigResponse {
    private UUID id;
    private StaffRole role;
    private int recommendedLoad;
    private int maxLoad;
}

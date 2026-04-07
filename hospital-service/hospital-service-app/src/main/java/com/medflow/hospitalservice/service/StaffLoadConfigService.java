package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.StaffLoadConfigResponse;
import com.medflow.hospitalservice.entity.StaffLoadConfig;
import com.medflow.hospitalservice.entity.enums.StaffRole;

import java.util.List;

public interface StaffLoadConfigService {
    StaffLoadConfig getByRole(StaffRole role);

    List<StaffLoadConfigResponse> getSupportedConfigs();

    StaffLoadConfigResponse updateConfig(StaffRole role, int recommendedLoad, int maxLoad);
}

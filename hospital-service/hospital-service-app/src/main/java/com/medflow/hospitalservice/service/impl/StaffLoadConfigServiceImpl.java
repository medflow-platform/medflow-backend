package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.dto.StaffLoadConfigResponse;
import com.medflow.hospitalservice.entity.StaffLoadConfig;
import com.medflow.hospitalservice.entity.enums.StaffRole;
import com.medflow.hospitalservice.exception.BadRequestException;
import com.medflow.hospitalservice.repository.StaffLoadConfigRepository;
import com.medflow.hospitalservice.service.StaffLoadConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StaffLoadConfigServiceImpl implements StaffLoadConfigService {

    private final StaffLoadConfigRepository repository;

    private static final int DEFAULT_DOCTOR_RECOMMENDED = 10;
    private static final int DEFAULT_DOCTOR_MAX = 15;
    private static final int DEFAULT_NURSE_RECOMMENDED = 5;
    private static final int DEFAULT_NURSE_MAX = 8;

    @Override
    @Transactional
    public StaffLoadConfig getByRole(StaffRole role) {
        ensureSupportedRole(role);
        return repository.findByRole(role).orElseGet(() -> repository.save(defaultForRole(role)));
    }

    @Override
    @Transactional
    public List<StaffLoadConfigResponse> getSupportedConfigs() {
        List<StaffLoadConfigResponse> configs = new ArrayList<>();
        configs.add(toResponse(getByRole(StaffRole.DOCTOR)));
        configs.add(toResponse(getByRole(StaffRole.NURSE)));
        return configs;
    }

    @Override
    @Transactional
    public StaffLoadConfigResponse updateConfig(StaffRole role, int recommendedLoad, int maxLoad) {
        ensureSupportedRole(role);
        if (recommendedLoad > maxLoad) {
            throw new BadRequestException("Recommended load cannot exceed max load.");
        }

        StaffLoadConfig config = repository.findByRole(role).orElseGet(() -> defaultForRole(role));
        config.setRecommendedLoad(recommendedLoad);
        config.setMaxLoad(maxLoad);
        return toResponse(repository.save(config));
    }

    private void ensureSupportedRole(StaffRole role) {
        if (role == null || (role != StaffRole.DOCTOR && role != StaffRole.NURSE)) {
            throw new BadRequestException("Load configuration is supported only for DOCTOR and NURSE roles.");
        }
    }

    private StaffLoadConfig defaultForRole(StaffRole role) {
        if (role == StaffRole.DOCTOR) {
            return StaffLoadConfig.builder()
                    .role(role)
                    .recommendedLoad(DEFAULT_DOCTOR_RECOMMENDED)
                    .maxLoad(DEFAULT_DOCTOR_MAX)
                    .build();
        }

        return StaffLoadConfig.builder()
                .role(role)
                .recommendedLoad(DEFAULT_NURSE_RECOMMENDED)
                .maxLoad(DEFAULT_NURSE_MAX)
                .build();
    }

    private StaffLoadConfigResponse toResponse(StaffLoadConfig config) {
        return StaffLoadConfigResponse.builder()
                .id(config.getId())
                .role(config.getRole())
                .recommendedLoad(config.getRecommendedLoad())
                .maxLoad(config.getMaxLoad())
                .build();
    }
}

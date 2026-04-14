package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.StaffLoadConfigRequest;
import com.medflow.hospitalservice.dto.StaffLoadConfigResponse;
import com.medflow.hospitalservice.entity.enums.StaffRole;
import com.medflow.hospitalservice.security.AdminAuthorization;
import com.medflow.hospitalservice.service.StaffLoadConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/staff-load-config")
@RequiredArgsConstructor
public class StaffLoadConfigController {

    private final StaffLoadConfigService staffLoadConfigService;

    @PreAuthorize(AdminAuthorization.ADMIN_ROLES)
    @GetMapping
    public ResponseEntity<List<StaffLoadConfigResponse>> getConfigs() {
        return ResponseEntity.ok(staffLoadConfigService.getSupportedConfigs());
    }

    @PreAuthorize(AdminAuthorization.ADMIN_ROLES)
    @PutMapping("/{role}")
    public ResponseEntity<StaffLoadConfigResponse> updateConfig(
            @PathVariable StaffRole role,
            @Valid @RequestBody StaffLoadConfigRequest request) {
        return ResponseEntity.ok(
                staffLoadConfigService.updateConfig(role, request.getRecommendedLoad(), request.getMaxLoad()));
    }
}

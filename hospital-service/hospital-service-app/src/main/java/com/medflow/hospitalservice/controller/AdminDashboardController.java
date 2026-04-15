package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.AdminDashboardOverviewResponse;
import com.medflow.hospitalservice.dto.AdminStaffListResponse;
import com.medflow.hospitalservice.dto.AdminDepartmentListResponse;
import com.medflow.hospitalservice.security.JwtClaimsExtractor;
import com.medflow.hospitalservice.service.AdminDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {

        private final AdminDashboardService adminDashboardService;
        private final JwtClaimsExtractor jwtClaimsExtractor;

        @PreAuthorize("hasAnyRole('ADMIN','STAFF_ADMIN','HOSPITAL')")
        @GetMapping("/overview")
        public ResponseEntity<AdminDashboardOverviewResponse> getOverview(
                        @RequestParam(name = "hospitalId", required = false) UUID hospitalId) {
                String systemRole = jwtClaimsExtractor.getSystemRole();
                UUID requesterHospitalId = jwtClaimsExtractor.getHospitalId();

                AdminDashboardOverviewResponse response = adminDashboardService
                                .getOverview(systemRole, requesterHospitalId, hospitalId);
                return ResponseEntity.ok(response);
        }

        @PreAuthorize("hasAnyRole('ADMIN','STAFF_ADMIN','HOSPITAL')")
        @GetMapping("/staff")
        public ResponseEntity<AdminStaffListResponse> getStaffList(
                        @RequestParam(name = "hospitalId", required = false) UUID hospitalId) {
                String systemRole = jwtClaimsExtractor.getSystemRole();
                UUID requesterHospitalId = jwtClaimsExtractor.getHospitalId();

                AdminStaffListResponse response = adminDashboardService
                                .getStaffList(systemRole, requesterHospitalId, hospitalId);
                return ResponseEntity.ok(response);
        }

        @PreAuthorize("hasAnyRole('ADMIN','STAFF_ADMIN','HOSPITAL')")
        @GetMapping("/departments")
        public ResponseEntity<AdminDepartmentListResponse> getDepartmentList(
                        @RequestParam(name = "hospitalId", required = false) UUID hospitalId) {
                String systemRole = jwtClaimsExtractor.getSystemRole();
                UUID requesterHospitalId = jwtClaimsExtractor.getHospitalId();

                AdminDepartmentListResponse response = adminDashboardService
                                .getDepartmentList(systemRole, requesterHospitalId, hospitalId);
                return ResponseEntity.ok(response);
        }
}

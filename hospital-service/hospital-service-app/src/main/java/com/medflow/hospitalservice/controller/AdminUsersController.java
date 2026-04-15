package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.AdminUserResponse;
import com.medflow.hospitalservice.dto.CreateAdminUserRequest;
import com.medflow.hospitalservice.dto.UpdateAdminUserRequest;
import com.medflow.hospitalservice.security.JwtClaimsExtractor;
import com.medflow.hospitalservice.service.AdminUsersManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUsersController {

    private final AdminUsersManagementService adminUsersManagementService;
    private final JwtClaimsExtractor jwtClaimsExtractor;

    private void validateAdminAccess() {
        String systemRole = jwtClaimsExtractor.getSystemRole();
        if (!"ADMIN".equalsIgnoreCase(systemRole)) {
            throw new SecurityException("Only ADMIN users can access this endpoint");
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<AdminUserResponse>> getAllUsers() {
        validateAdminAccess();
        return ResponseEntity.ok(adminUsersManagementService.getAllUsers());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{userId}")
    public ResponseEntity<AdminUserResponse> getUserById(@PathVariable UUID userId) {
        validateAdminAccess();
        return ResponseEntity.ok(adminUsersManagementService.getUserById(userId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<AdminUserResponse> createUser(
            @RequestBody CreateAdminUserRequest request) {
        validateAdminAccess();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminUsersManagementService.createUser(request));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{userId}")
    public ResponseEntity<AdminUserResponse> updateUser(
            @PathVariable UUID userId,
            @RequestBody UpdateAdminUserRequest request) {
        validateAdminAccess();
        return ResponseEntity.ok(adminUsersManagementService.updateUser(userId, request));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID userId) {
        validateAdminAccess();
        adminUsersManagementService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{userId}/status")
    public ResponseEntity<AdminUserResponse> changeUserStatus(
            @PathVariable UUID userId,
            @RequestBody ChangeUserStatusRequest request) {
        validateAdminAccess();
        return ResponseEntity.ok(adminUsersManagementService.changeUserStatus(userId, request.getStatus()));
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ChangeUserStatusRequest {
        private String status;
    }
}

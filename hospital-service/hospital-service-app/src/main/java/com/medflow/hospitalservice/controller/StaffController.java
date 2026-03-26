package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.AdminCreateStaffRequest;
import com.medflow.hospitalservice.dto.AdminCreateStaffResponse;
import com.medflow.hospitalservice.dto.StaffDetailResponse;
import com.medflow.hospitalservice.dto.StaffRoomAssignmentRequest;
import com.medflow.hospitalservice.dto.StaffRequest;
import com.medflow.hospitalservice.dto.StaffResponse;
import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.mapper.StaffMapper;
import com.medflow.hospitalservice.mapper.RoomMapper;
import com.medflow.hospitalservice.service.DepartmentService;
import com.medflow.hospitalservice.service.HospitalService;
import com.medflow.hospitalservice.service.AdminStaffProvisioningService;
import com.medflow.hospitalservice.service.StaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
public class StaffController {

    private final StaffService staffService;
    private final HospitalService hospitalService;
    private final DepartmentService departmentService;
    private final AdminStaffProvisioningService adminStaffProvisioningService;

    private UUID getAuthenticatedUserId() {
        String userIdStr = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return UUID.fromString(userIdStr);
    }

    @PostMapping
    public ResponseEntity<StaffResponse> create(@Valid @RequestBody StaffRequest request) {
        Hospital hospital = hospitalService.findByUserId(getAuthenticatedUserId());
        Department department = request.getDepartmentId() != null ? departmentService.getById(request.getDepartmentId())
                : null;

        StaffResponse response = StaffMapper.toResponse(
                staffService.create(StaffMapper.toEntity(request, hospital, department)));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/admin/create")
    public ResponseEntity<AdminCreateStaffResponse> createByAdmin(
            @Valid @RequestBody AdminCreateStaffRequest request,
            HttpServletRequest httpRequest) {
        Hospital hospital = hospitalService.findByUserId(getAuthenticatedUserId());
        String authorizationHeader = httpRequest.getHeader("Authorization");

        AdminCreateStaffResponse response = adminStaffProvisioningService.createStaffWithUser(
                request,
                hospital,
                authorizationHeader);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<StaffResponse>> getAll() {
        List<StaffResponse> response = staffService.getAll().stream()
                .map(StaffMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<StaffResponse> getById(@PathVariable UUID id) {
        StaffResponse response = StaffMapper.toResponse(staffService.getById(id));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/detail")
    public ResponseEntity<StaffDetailResponse> getDetail(@PathVariable UUID id) {
        Hospital hospital = hospitalService.findByUserId(getAuthenticatedUserId());
        return ResponseEntity.ok(staffService.getDetail(id, hospital));
    }

    @GetMapping("/me")
    public ResponseEntity<List<StaffResponse>> getMyStaff() {
        Hospital hospital = hospitalService.findByUserId(getAuthenticatedUserId());
        List<StaffResponse> response = staffService.getByHospital(hospital).stream()
                .map(StaffMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<StaffResponse> update(@PathVariable UUID id, @Valid @RequestBody StaffRequest request) {
        Hospital hospital = hospitalService.findByUserId(getAuthenticatedUserId());
        Department department = request.getDepartmentId() != null
                ? departmentService.getByIdAndHospital(request.getDepartmentId(), hospital)
                : null;

        StaffResponse response = StaffMapper.toResponse(
                staffService.update(id, StaffMapper.toEntity(request, hospital, department), hospital));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/assignments/rooms")
    public ResponseEntity<List<com.medflow.hospitalservice.dto.RoomResponse>> assignRooms(
            @PathVariable UUID id,
            @Valid @RequestBody StaffRoomAssignmentRequest request) {
        Hospital hospital = hospitalService.findByUserId(getAuthenticatedUserId());

        return ResponseEntity.ok(staffService.assignRooms(id, hospital, request.getRoomIds())
                .stream()
                .map(RoomMapper::toResponse)
                .collect(Collectors.toList()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        Hospital hospital = hospitalService.findByUserId(getAuthenticatedUserId());
        staffService.delete(id, hospital);
        return ResponseEntity.noContent().build();
    }
}

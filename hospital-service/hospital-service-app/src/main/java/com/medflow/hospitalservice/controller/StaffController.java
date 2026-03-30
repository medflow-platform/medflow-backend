package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.AdminCreateStaffRequest;
import com.medflow.hospitalservice.dto.AdminCreateStaffResponse;
import com.medflow.hospitalservice.dto.StaffDetailResponse;
import com.medflow.hospitalservice.dto.StaffJwtInfoResponse;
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
import com.medflow.hospitalservice.service.integration.UserProvisioningClient;
import com.medflow.hospitalservice.dto.integration.UserInfoResponse;
import com.medflow.hospitalservice.security.AdminAuthorization;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
    private final UserProvisioningClient userProvisioningClient;

    private UUID getAuthenticatedUserId() {
        String userIdStr = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return UUID.fromString(userIdStr);
    }

    @PreAuthorize(AdminAuthorization.ADMIN_ROLES)
    @PostMapping
    public ResponseEntity<StaffResponse> create(@Valid @RequestBody StaffRequest request) {
        Hospital hospital = hospitalService.findByUserId(getAuthenticatedUserId());
        Department department = request.getDepartmentId() != null ? departmentService.getById(request.getDepartmentId())
                : null;

        StaffResponse response = StaffMapper.toResponse(
                staffService.create(StaffMapper.toEntity(request, hospital, department)));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize(AdminAuthorization.ADMIN_ROLES)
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

    @PreAuthorize("hasAnyRole('STAFF_ADMIN','HOSPITAL','DOCTOR','NURSE')")
    @GetMapping
    public ResponseEntity<List<StaffResponse>> getAll() {
        Hospital hospital = hospitalService.findByUserId(getAuthenticatedUserId());
        List<StaffResponse> response = staffService.getByHospital(hospital).stream()
                .map(StaffMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyRole('STAFF_ADMIN','HOSPITAL','DOCTOR','NURSE')")
    @GetMapping("/{id}")
    public ResponseEntity<StaffResponse> getById(@PathVariable UUID id) {
        StaffResponse response = StaffMapper.toResponse(staffService.getById(id));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/internal/by-user/{userId}")
    public ResponseEntity<StaffJwtInfoResponse> getByUserId(@PathVariable UUID userId) {
        return staffService.getByUserId(userId)
                .map(staff -> ResponseEntity.ok(StaffJwtInfoResponse.builder()
                        .userId(staff.getUserId())
                        .hospitalId(staff.getHospital() != null ? staff.getHospital().getId() : null)
                        .role(staff.getRole())
                        .build()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PreAuthorize("hasAnyRole('STAFF_ADMIN','HOSPITAL','DOCTOR','NURSE')")
    @GetMapping("/{id}/detail")
    public ResponseEntity<StaffDetailResponse> getDetail(@PathVariable UUID id) {
        Hospital hospital = hospitalService.findByUserId(getAuthenticatedUserId());
        return ResponseEntity.ok(staffService.getDetail(id, hospital));
    }

    @PreAuthorize("hasAnyRole('STAFF_ADMIN','HOSPITAL','DOCTOR','NURSE')")
    @GetMapping("/me")
    public ResponseEntity<List<StaffResponse>> getMyStaff() {
        Hospital hospital = hospitalService.findByUserId(getAuthenticatedUserId());
        List<StaffResponse> response = staffService.getByHospital(hospital).stream()
                .map(staff -> {
                    StaffResponse staffResponse = StaffMapper.toResponse(staff);
                    // Enrich with user info if firstName/lastName are empty
                    if ((staffResponse.getFirstName() == null || staffResponse.getFirstName().isBlank()) &&
                            (staffResponse.getLastName() == null || staffResponse.getLastName().isBlank())) {
                        try {
                            UserInfoResponse userInfo = userProvisioningClient.getUserInfo(staff.getUserId());
                            if (userInfo != null) {
                                staffResponse.setFirstName(userInfo.getFirstName());
                                staffResponse.setLastName(userInfo.getLastName());
                            }
                        } catch (Exception e) {
                            // Log but continue - user service might not be available
                        }
                    }
                    return staffResponse;
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @PreAuthorize(AdminAuthorization.ADMIN_ROLES)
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

    @PreAuthorize(AdminAuthorization.ADMIN_ROLES)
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

    @PreAuthorize(AdminAuthorization.ADMIN_ROLES)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        Hospital hospital = hospitalService.findByUserId(getAuthenticatedUserId());
        staffService.delete(id, hospital);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('NURSE')")
    @GetMapping("/me/rooms")
    public ResponseEntity<List<com.medflow.hospitalservice.dto.NurseRoomResponse>> getMyRooms() {
        UUID userId = getAuthenticatedUserId();
        List<com.medflow.hospitalservice.entity.Room> rooms = staffService.getRoomsForCurrentStaff(userId);

        List<com.medflow.hospitalservice.dto.NurseRoomResponse> response = rooms.stream()
                .map(room -> com.medflow.hospitalservice.dto.NurseRoomResponse.builder()
                        .id(room.getId())
                        .roomNumber(room.getRoomNumber())
                        .status(room.getStatus())
                        .departmentName(room.getDepartment() != null ? room.getDepartment().getName() : "N/A")
                        .floorName(room.getFloor() != null ? room.getFloor().getName() : "N/A")
                        .capacity(room.getCapacity())
                        .build())
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }
}

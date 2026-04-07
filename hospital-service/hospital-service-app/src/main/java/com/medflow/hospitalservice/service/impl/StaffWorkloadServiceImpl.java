package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.dto.StaffWorkloadValidationResponse;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.Staff;
import com.medflow.hospitalservice.entity.enums.BedStatus;
import com.medflow.hospitalservice.entity.enums.StaffRole;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.BedRepository;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.repository.StaffRepository;
import com.medflow.hospitalservice.service.StaffLoadConfigService;
import com.medflow.hospitalservice.service.StaffWorkloadService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StaffWorkloadServiceImpl implements StaffWorkloadService {

    private final StaffRepository staffRepository;
    private final RoomRepository roomRepository;
    private final BedRepository bedRepository;
    private final StaffLoadConfigService staffLoadConfigService;

    @Override
    public int countPatientsForNurse(UUID nurseId) {
        Staff nurse = staffRepository.findById(nurseId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found with id: " + nurseId));
        List<Room> rooms = roomRepository.findByAssignedStaff(nurse);
        if (rooms.isEmpty()) {
            return 0;
        }
        return (int) bedRepository.countByRoomInAndStatus(rooms, BedStatus.OCCUPIED);
    }

    @Override
    public int countPatientsForDoctor(UUID doctorId) {
        Staff doctor = staffRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found with id: " + doctorId));
        List<Room> rooms = roomRepository.findByAssignedStaff(doctor);
        if (rooms.isEmpty()) {
            return 0;
        }
        return (int) bedRepository.countByRoomInAndStatus(rooms, BedStatus.OCCUPIED);
    }

    @Override
    public StaffWorkloadValidationResponse evaluateProjectedLoad(Staff staff, List<Room> projectedRooms) {
        StaffRole role = staff.getRole();
        if (role != StaffRole.DOCTOR && role != StaffRole.NURSE) {
            return StaffWorkloadValidationResponse.builder()
                    .status(StaffWorkloadValidationResponse.ValidationStatus.OK)
                    .message("Workload limits are not applied for this role.")
                    .role(role)
                    .currentLoad(0)
                    .projectedLoad(0)
                    .recommendedLoad(0)
                    .maxLoad(0)
                    .build();
        }

        int currentLoad = role == StaffRole.NURSE
                ? countPatientsForNurse(staff.getId())
                : countPatientsForDoctor(staff.getId());

        int projectedLoad = projectedRooms == null || projectedRooms.isEmpty()
                ? 0
                : (int) bedRepository.countByRoomInAndStatus(projectedRooms, BedStatus.OCCUPIED);

        var config = staffLoadConfigService.getByRole(role);
        int recommendedLoad = config.getRecommendedLoad();
        int maxLoad = config.getMaxLoad();
        String basisText = role == StaffRole.NURSE
                ? "assigned patients (occupied beds)"
                : "patients across assigned rooms";

        if (projectedLoad >= maxLoad) {
            return StaffWorkloadValidationResponse.builder()
                    .status(StaffWorkloadValidationResponse.ValidationStatus.BLOCKED)
                    .message("Projected " + basisText + " exceeds the maximum allowed load for " + role + ".")
                    .role(role)
                    .currentLoad(currentLoad)
                    .projectedLoad(projectedLoad)
                    .recommendedLoad(recommendedLoad)
                    .maxLoad(maxLoad)
                    .build();
        }

        if (projectedLoad >= recommendedLoad) {
            return StaffWorkloadValidationResponse.builder()
                    .status(StaffWorkloadValidationResponse.ValidationStatus.WARNING)
                    .message("Projected " + basisText + " is above the recommended load for " + role + ".")
                    .role(role)
                    .currentLoad(currentLoad)
                    .projectedLoad(projectedLoad)
                    .recommendedLoad(recommendedLoad)
                    .maxLoad(maxLoad)
                    .build();
        }

        return StaffWorkloadValidationResponse.builder()
                .status(StaffWorkloadValidationResponse.ValidationStatus.OK)
                .message("Projected " + basisText + " is within limits.")
                .role(role)
                .currentLoad(currentLoad)
                .projectedLoad(projectedLoad)
                .recommendedLoad(recommendedLoad)
                .maxLoad(maxLoad)
                .build();
    }
}

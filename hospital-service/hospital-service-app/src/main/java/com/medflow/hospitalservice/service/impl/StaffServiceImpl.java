package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.dto.StaffAssignedRoomResponse;
import com.medflow.hospitalservice.dto.StaffDetailResponse;
import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.Staff;
import com.medflow.hospitalservice.exception.BadRequestException;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.mapper.StaffMapper;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.repository.StaffRepository;
import com.medflow.hospitalservice.security.JwtClaimsExtractor;
import com.medflow.hospitalservice.service.StaffService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StaffServiceImpl implements StaffService {

    private final StaffRepository repository;
    private final RoomRepository roomRepository;
    private final JwtClaimsExtractor jwtClaimsExtractor;

    @Override
    public Staff create(Staff staff) {
        return repository.save(staff);
    }

    @Override
    public List<Staff> getAll() {
        return repository.findAll();
    }

    @Override
    public List<Staff> getByHospital(Hospital hospital) {
        return repository.findByHospital(hospital);
    }

    @Override
    public List<Staff> getByDepartment(Department department) {
        return repository.findByDepartment(department);
    }

    @Override
    public Staff getById(UUID id) {
        UUID hospitalId = jwtClaimsExtractor.getHospitalId();
        if (hospitalId == null) {
            throw new SecurityException("HospitalId not found in token. Access denied.");
        }

        return repository.findByIdAndHospitalId(id, hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found with id: " + id));
    }

    @Override
    public Optional<Staff> getByUserId(UUID userId) {
        return repository.findByUserId(userId);
    }

    @Override
    public Staff getByIdAndHospital(UUID id, Hospital hospital) {
        return repository.findByIdAndHospital(id, hospital)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found with id: " + id));
    }

    @Override
    public Staff update(UUID id, Staff staff) {
        Staff existing = getById(id);
        existing.setUserId(staff.getUserId());
        existing.setFirstName(staff.getFirstName());
        existing.setLastName(staff.getLastName());
        existing.setHospital(staff.getHospital());
        existing.setDepartment(staff.getDepartment());
        existing.setRole(staff.getRole());
        existing.setEmploymentType(staff.getEmploymentType());
        existing.setStatus(staff.getStatus());
        return repository.save(existing);
    }

    @Override
    public Staff update(UUID id, Staff staff, Hospital hospital) {
        Staff existing = getByIdAndHospital(id, hospital);
        existing.setUserId(staff.getUserId());
        existing.setFirstName(staff.getFirstName());
        existing.setLastName(staff.getLastName());
        existing.setHospital(hospital);
        existing.setDepartment(staff.getDepartment());
        existing.setRole(staff.getRole());
        existing.setEmploymentType(staff.getEmploymentType());
        existing.setStatus(staff.getStatus());
        return repository.save(existing);
    }

    @Override
    public void delete(UUID id) {
        UUID hospitalId = jwtClaimsExtractor.getHospitalId();
        if (hospitalId == null) {
            throw new SecurityException("HospitalId not found in token. Access denied.");
        }

        Staff staff = repository.findByIdAndHospitalId(id, hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found with id: " + id));

        List<Room> assignedRooms = roomRepository.findByResponsibleStaff(staff);
        if (!assignedRooms.isEmpty()) {
            assignedRooms.forEach(room -> room.setResponsibleStaff(null));
            roomRepository.saveAll(assignedRooms);
        }

        repository.delete(staff);
    }

    @Override
    public void delete(UUID id, Hospital hospital) {
        Staff staff = getByIdAndHospital(id, hospital);

        List<Room> assignedRooms = roomRepository.findByResponsibleStaff(staff);
        if (!assignedRooms.isEmpty()) {
            assignedRooms.forEach(room -> room.setResponsibleStaff(null));
            roomRepository.saveAll(assignedRooms);
        }

        repository.delete(staff);
    }

    @Override
    public StaffDetailResponse getDetail(UUID id, Hospital hospital) {
        Staff staff = getByIdAndHospital(id, hospital);
        List<Room> assignedRooms = roomRepository.findByResponsibleStaff(staff);

        List<StaffAssignedRoomResponse> roomResponses = assignedRooms.stream()
                .map(room -> StaffAssignedRoomResponse.builder()
                        .roomId(room.getId())
                        .roomNumber(room.getRoomNumber())
                        .roomStatus(room.getStatus())
                        .floorId(room.getFloor() != null ? room.getFloor().getId() : null)
                        .floorName(room.getFloor() != null ? room.getFloor().getName() : null)
                        .departmentId(room.getDepartment() != null ? room.getDepartment().getId() : null)
                        .departmentName(room.getDepartment() != null ? room.getDepartment().getName() : null)
                        .build())
                .collect(Collectors.toList());

        long distinctDepartments = roomResponses.stream()
                .map(StaffAssignedRoomResponse::getDepartmentId)
                .filter(departmentId -> departmentId != null)
                .collect(Collectors.toCollection(LinkedHashSet::new))
                .size();

        String summary = "Assigned to " + roomResponses.size() + " room(s)";
        if (distinctDepartments > 0) {
            summary += " across " + distinctDepartments + " department(s)";
        }
        summary += ".";

        return StaffDetailResponse.builder()
                .staff(StaffMapper.toResponse(staff))
                .assignedRooms(roomResponses)
                .assignedRoomCount(roomResponses.size())
                .activitySummary(summary)
                .build();
    }

    @Override
    public List<Room> assignRooms(UUID id, Hospital hospital, List<UUID> roomIds) {
        Staff staff = getByIdAndHospital(id, hospital);

        List<UUID> uniqueRoomIds = roomIds == null
                ? List.of()
                : new ArrayList<>(new LinkedHashSet<>(roomIds));

        List<Room> existingAssignedRooms = roomRepository.findByResponsibleStaff(staff);
        if (!existingAssignedRooms.isEmpty()) {
            existingAssignedRooms.forEach(room -> room.setResponsibleStaff(null));
            roomRepository.saveAll(existingAssignedRooms);
        }

        if (uniqueRoomIds.isEmpty()) {
            return List.of();
        }

        List<Room> targetRooms = roomRepository.findAllById(uniqueRoomIds);
        if (targetRooms.size() != uniqueRoomIds.size()) {
            throw new BadRequestException("One or more rooms were not found.");
        }

        for (Room room : targetRooms) {
            if (room.getHospital() == null || !room.getHospital().getId().equals(hospital.getId())) {
                throw new BadRequestException("One or more rooms do not belong to your hospital.");
            }
        }

        targetRooms.forEach(room -> room.setResponsibleStaff(staff));
        return roomRepository.saveAll(targetRooms);
    }

    @Override
    public List<Room> getRoomsForCurrentStaff(UUID userId) {
        return repository.findByUserId(userId)
                .map(staff -> roomRepository.findByResponsibleStaff(staff))
                .orElse(List.of());
    }
}
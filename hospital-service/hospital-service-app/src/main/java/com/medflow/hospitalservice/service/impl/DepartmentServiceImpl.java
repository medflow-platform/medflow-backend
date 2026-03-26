package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.dto.DepartmentResponse;
import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.enums.BedStatus;
import com.medflow.hospitalservice.entity.enums.DepartmentStatus;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.mapper.DepartmentMapper;
import com.medflow.hospitalservice.repository.BedRepository;
import com.medflow.hospitalservice.repository.DepartmentRepository;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.service.DepartmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository repository;
    private final RoomRepository roomRepository;
    private final BedRepository bedRepository;

    private static final String DEFAULT_COLOR = "#0092DF";

    @Override
    public Department create(Department department) {
        if (department.getStatus() == null) {
            department.setStatus(DepartmentStatus.ACTIVE);
        }
        if (department.getColor() == null || department.getColor().isBlank()) {
            department.setColor(DEFAULT_COLOR);
        }
        return repository.save(department);
    }

    @Override
    public List<Department> getAll() {
        return repository.findAll();
    }

    @Override
    public List<Department> getByHospital(Hospital hospital) {
        return repository.findByHospital(hospital);
    }

    @Override
    public Department getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
    }

    @Override
    public Department getByIdAndHospital(UUID id, Hospital hospital) {
        return repository.findByIdAndHospital(id, hospital)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
    }

    @Override
    public Department update(UUID id, Department department) {
        Department existing = getById(id);
        existing.setName(department.getName());
        existing.setDescription(department.getDescription());
        existing.setColor(
                department.getColor() == null || department.getColor().isBlank()
                        ? DEFAULT_COLOR
                        : department.getColor());
        existing.setStatus(department.getStatus() != null ? department.getStatus() : existing.getStatus());
        existing.setHospital(department.getHospital());
        return repository.save(existing);
    }

    @Override
    public Department update(UUID id, Department department, Hospital hospital) {
        Department existing = getByIdAndHospital(id, hospital);
        existing.setName(department.getName());
        existing.setDescription(department.getDescription());
        existing.setColor(
                department.getColor() == null || department.getColor().isBlank()
                        ? DEFAULT_COLOR
                        : department.getColor());
        existing.setStatus(department.getStatus() != null ? department.getStatus() : existing.getStatus());
        return repository.save(existing);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }

    @Override
    public void delete(UUID id, Hospital hospital) {
        Department existing = getByIdAndHospital(id, hospital);
        repository.delete(existing);
    }

    @Override
    public DepartmentResponse toResponseWithStats(Department department) {
        List<Room> rooms = roomRepository.findByDepartment(department);
        int roomCount = rooms.size();

        if (rooms.isEmpty()) {
            return DepartmentMapper.toResponseWithStats(department, roomCount, 0, 0, 0.0);
        }

        int bedCount = (int) bedRepository.countByRoomIn(rooms);
        int occupiedBedCount = (int) bedRepository.countByRoomInAndStatus(rooms, BedStatus.OCCUPIED);
        double occupancyRate = bedCount == 0 ? 0.0 : (occupiedBedCount * 100.0) / bedCount;

        return DepartmentMapper.toResponseWithStats(department, roomCount, bedCount, occupiedBedCount, occupancyRate);
    }

    @Override
    public List<DepartmentResponse> getByHospitalWithStats(Hospital hospital) {
        return getByHospital(hospital).stream()
                .map(this::toResponseWithStats)
                .toList();
    }
}
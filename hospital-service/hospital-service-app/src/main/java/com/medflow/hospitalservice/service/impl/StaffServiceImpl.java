package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.entity.Staff;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.StaffRepository;
import com.medflow.hospitalservice.service.StaffService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StaffServiceImpl implements StaffService {

    private final StaffRepository repository;

    @Override
    public Staff create(Staff staff) {
        return repository.save(staff);
    }

    @Override
    public List<Staff> getAll() {
        return repository.findAll();
    }

    @Override
    public List<Staff> getByHospital(UUID hospitalId) {
        return repository.findByHospitalId(hospitalId);
    }

    @Override
    public List<Staff> getByDepartment(UUID departmentId) {
        return repository.findByDepartmentId(departmentId);
    }

    @Override
    public Staff getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found with id: " + id));
    }

    @Override
    public Staff update(UUID id, Staff staff) {
        Staff existing = getById(id);
        existing.setUserId(staff.getUserId());
        existing.setHospitalId(staff.getHospitalId());
        existing.setDepartmentId(staff.getDepartmentId());
        existing.setRole(staff.getRole());
        existing.setEmploymentType(staff.getEmploymentType());
        existing.setStatus(staff.getStatus());
        return repository.save(existing);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
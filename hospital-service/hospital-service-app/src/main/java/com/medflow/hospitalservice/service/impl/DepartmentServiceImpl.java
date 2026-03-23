package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.DepartmentRepository;
import com.medflow.hospitalservice.service.DepartmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository repository;

    @Override
    public Department create(Department department) {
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
    public Department update(UUID id, Department department) {
        Department existing = getById(id);
        existing.setName(department.getName());
        existing.setDescription(department.getDescription());
        existing.setStatus(department.getStatus());
        existing.setHospital(department.getHospital());
        return repository.save(existing);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
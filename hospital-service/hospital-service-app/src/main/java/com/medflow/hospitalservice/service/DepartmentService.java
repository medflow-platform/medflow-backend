package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Hospital;

import java.util.List;
import java.util.UUID;

public interface DepartmentService {
    Department create(Department department);
    List<Department> getAll();
    List<Department> getByHospital(Hospital hospital);
    Department getById(UUID id);
    Department update(UUID id, Department department);
    void delete(UUID id);
}
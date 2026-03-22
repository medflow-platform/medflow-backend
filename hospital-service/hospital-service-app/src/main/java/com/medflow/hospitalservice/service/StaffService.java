package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.entity.Staff;

import java.util.List;
import java.util.UUID;

public interface StaffService {

    Staff create(Staff staff);

    List<Staff> getAll();

    List<Staff> getByHospital(UUID hospitalId);

    List<Staff> getByDepartment(UUID departmentId);

    Staff getById(UUID id);

    Staff update(UUID id, Staff staff);

    void delete(UUID id);
}
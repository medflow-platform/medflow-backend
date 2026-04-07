package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.StaffWorkloadValidationResponse;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.Staff;

import java.util.List;
import java.util.UUID;

public interface StaffWorkloadService {
    int countPatientsForNurse(UUID nurseId);

    int countPatientsForDoctor(UUID doctorId);

    StaffWorkloadValidationResponse evaluateProjectedLoad(Staff staff, List<Room> projectedRooms);
}

package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.AffiliationDTO;
import com.medflow.hospitalservice.dto.DepartmentDTO;
import com.medflow.hospitalservice.dto.RoomDTO;
import com.medflow.hospitalservice.entity.enums.AffiliationStatus;

import java.util.List;

public interface HospitalService {
    DepartmentDTO addDepartment(DepartmentDTO departmentDTO);
    List<DepartmentDTO> getDepartmentsByHospitalId(Long hospitalId);
    DepartmentDTO getDepartmentById(Long id);

    AffiliationDTO addAffiliation(AffiliationDTO affiliationDTO);
    List<AffiliationDTO> getAffiliationsByHospitalId(Long hospitalId);
    List<AffiliationDTO> getAffiliationsByDoctorId(Long doctorId);
    AffiliationDTO updateAffiliationStatus(Long id, AffiliationStatus status);

    RoomDTO addRoom(RoomDTO roomDTO);
    List<RoomDTO> getRoomsByHospitalId(Long hospitalId);
    RoomDTO updateRoomOccupancy(Long id, Integer currentOccupancy);
}

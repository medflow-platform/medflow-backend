package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.AffiliationDTO;
import com.medflow.hospitalservice.dto.DepartmentDTO;
import com.medflow.hospitalservice.dto.RoomDTO;
import com.medflow.hospitalservice.entity.enums.AffiliationStatus;
import com.medflow.hospitalservice.service.HospitalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/hospitals")
@RequiredArgsConstructor
public class HospitalController {

    private final HospitalService hospitalService;

    // Departments
    @PostMapping("/departments")
    public ResponseEntity<DepartmentDTO> addDepartment(@Valid @RequestBody DepartmentDTO departmentDTO) {
        return new ResponseEntity<>(hospitalService.addDepartment(departmentDTO), HttpStatus.CREATED);
    }

    @GetMapping("/{hospitalId}/departments")
    public ResponseEntity<List<DepartmentDTO>> getDepartmentsByHospitalId(@PathVariable Long hospitalId) {
        return ResponseEntity.ok(hospitalService.getDepartmentsByHospitalId(hospitalId));
    }

    @GetMapping("/departments/{id}")
    public ResponseEntity<DepartmentDTO> getDepartmentById(@PathVariable Long id) {
        return ResponseEntity.ok(hospitalService.getDepartmentById(id));
    }

    // Affiliations
    @PostMapping("/affiliations")
    public ResponseEntity<AffiliationDTO> addAffiliation(@Valid @RequestBody AffiliationDTO affiliationDTO) {
        return new ResponseEntity<>(hospitalService.addAffiliation(affiliationDTO), HttpStatus.CREATED);
    }

    @GetMapping("/{hospitalId}/doctors")
    public ResponseEntity<List<AffiliationDTO>> getAffiliationsByHospitalId(@PathVariable Long hospitalId) {
        return ResponseEntity.ok(hospitalService.getAffiliationsByHospitalId(hospitalId));
    }

    @GetMapping("/doctors/{doctorId}/affiliations")
    public ResponseEntity<List<AffiliationDTO>> getAffiliationsByDoctorId(@PathVariable Long doctorId) {
        return ResponseEntity.ok(hospitalService.getAffiliationsByDoctorId(doctorId));
    }

    @PutMapping("/affiliations/{id}/status")
    public ResponseEntity<AffiliationDTO> updateAffiliationStatus(
            @PathVariable Long id, @RequestParam AffiliationStatus status) {
        return ResponseEntity.ok(hospitalService.updateAffiliationStatus(id, status));
    }

    // Rooms
    @PostMapping("/rooms")
    public ResponseEntity<RoomDTO> addRoom(@Valid @RequestBody RoomDTO roomDTO) {
        return new ResponseEntity<>(hospitalService.addRoom(roomDTO), HttpStatus.CREATED);
    }

    @GetMapping("/{hospitalId}/rooms")
    public ResponseEntity<List<RoomDTO>> getRoomsByHospitalId(@PathVariable Long hospitalId) {
        return ResponseEntity.ok(hospitalService.getRoomsByHospitalId(hospitalId));
    }

    @PutMapping("/rooms/{id}/occupancy")
    public ResponseEntity<RoomDTO> updateRoomOccupancy(
            @PathVariable Long id, @RequestParam Integer currentOccupancy) {
        return ResponseEntity.ok(hospitalService.updateRoomOccupancy(id, currentOccupancy));
    }
}

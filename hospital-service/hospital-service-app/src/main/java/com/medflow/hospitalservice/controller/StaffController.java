package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.StaffRequest;
import com.medflow.hospitalservice.dto.StaffResponse;
import com.medflow.hospitalservice.mapper.StaffMapper;
import com.medflow.hospitalservice.service.StaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
public class StaffController {

    private final StaffService staffService;

    @PostMapping
    public ResponseEntity<StaffResponse> create(@Valid @RequestBody StaffRequest request) {
        StaffResponse response = StaffMapper.toResponse(
                staffService.create(StaffMapper.toEntity(request))
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<StaffResponse>> getAll() {
        List<StaffResponse> response = staffService.getAll().stream()
                .map(StaffMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<StaffResponse> getById(@PathVariable UUID id) {
        StaffResponse response = StaffMapper.toResponse(staffService.getById(id));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/hospital/{hospitalId}")
    public ResponseEntity<List<StaffResponse>> getByHospital(@PathVariable UUID hospitalId) {
        List<StaffResponse> response = staffService.getByHospital(hospitalId).stream()
                .map(StaffMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<StaffResponse> update(@PathVariable UUID id, @Valid @RequestBody StaffRequest request) {
        StaffResponse response = StaffMapper.toResponse(
                staffService.update(id, StaffMapper.toEntity(request))
        );
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        staffService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

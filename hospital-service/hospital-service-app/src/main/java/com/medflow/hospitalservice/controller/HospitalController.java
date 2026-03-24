package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.HospitalRequest;
import com.medflow.hospitalservice.dto.HospitalProvisionRequest;
import com.medflow.hospitalservice.dto.HospitalResponse;
import com.medflow.hospitalservice.mapper.HospitalMapper;
import com.medflow.hospitalservice.service.HospitalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/hospitals")
@RequiredArgsConstructor
@Slf4j
public class HospitalController {

    private final HospitalService hospitalService;

    @PostMapping("/me")
    public ResponseEntity<HospitalResponse> createMe(@RequestBody(required = false) HospitalProvisionRequest request) {
        String userIdStr = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        UUID authenticatedUserId = UUID.fromString(userIdStr);

        if (request != null && request.getUserId() != null && !authenticatedUserId.equals(request.getUserId())) {
            log.warn(
                    "Provisioning request userId {} does not match authenticated userId {}. Using authenticated userId.",
                    request.getUserId(), authenticatedUserId);
        }

        String requestedName = request != null ? request.getName() : null;
        HospitalResponse response = HospitalMapper
                .toResponse(hospitalService.create(authenticatedUserId, requestedName));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<HospitalResponse>> getAll() {
        List<HospitalResponse> response = hospitalService.getAll().stream()
                .map(HospitalMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<HospitalResponse> getById(@PathVariable UUID id) {
        HospitalResponse response = HospitalMapper.toResponse(hospitalService.getById(id));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<HospitalResponse> update(@PathVariable UUID id, @Valid @RequestBody HospitalRequest request) {
        String userIdStr = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        UUID userId = UUID.fromString(userIdStr);
        HospitalResponse response = HospitalMapper.toResponse(
                hospitalService.update(id, HospitalMapper.toEntity(request, userId)));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        hospitalService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

package com.medflow.appointmentservice.controller;

import com.medflow.appointmentservice.dto.AvailabilityDTO;
import com.medflow.appointmentservice.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/availabilities")
@RequiredArgsConstructor
public class AvailabilityController {

    private final AppointmentService appointmentService;

    @PostMapping
    public ResponseEntity<AvailabilityDTO> addAvailability(@Valid @RequestBody AvailabilityDTO dto) {
        return new ResponseEntity<>(appointmentService.addAvailability(dto), HttpStatus.CREATED);
    }

    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<AvailabilityDTO>> getDoctorAvailability(@PathVariable Long doctorId) {
        return ResponseEntity.ok(appointmentService.getDoctorAvailability(doctorId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAvailability(@PathVariable Long id) {
        appointmentService.deleteAvailability(id);
        return ResponseEntity.noContent().build();
    }
}

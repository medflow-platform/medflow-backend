package com.medflow.appointmentservice.controller;

import com.medflow.appointmentservice.dto.AppointmentDTO;
import com.medflow.appointmentservice.mapper.AppointmentMapper;
import com.medflow.appointmentservice.service.AppointmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;
import java.util.List;

@RestController
@RequestMapping("/api/v1/patients")
public class PatientAppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    @GetMapping("/{patientId}/is-first-appointment")
    public ResponseEntity<Map<String, Boolean>> isFirstAppointment(
            @PathVariable UUID patientId,
            @RequestParam(required = false) UUID doctorId) {
        boolean isFirst = appointmentService.isFirstAppointment(patientId, doctorId);
        return ResponseEntity.ok(Map.of("isFirstAppointment", isFirst));
    }

    @GetMapping("/{patientId}/appointments")
    public ResponseEntity<List<AppointmentDTO>> getPatientAppointments(@PathVariable UUID patientId) {
        return ResponseEntity.ok(
                AppointmentMapper.toDTOList(appointmentService.getAppointmentsByPatientId(patientId))
        );
    }
}

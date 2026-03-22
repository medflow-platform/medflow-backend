package com.medflow.appointmentservice.controller;

import com.medflow.appointmentservice.dto.AppointmentDTO;
import com.medflow.appointmentservice.entity.Appointment;
import com.medflow.appointmentservice.mapper.AppointmentMapper;
import com.medflow.appointmentservice.service.AppointmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    // DTO classes for request bodies
    public static class CreateAppointmentRequest {
        private Appointment appointment;

        // Getters and setters
        public Appointment getAppointment() { return appointment; }
        public void setAppointment(Appointment appointment) { this.appointment = appointment; }
    }

    public static class PostponeRequest {
        private LocalDateTime newScheduledAt;

        public LocalDateTime getNewScheduledAt() { return newScheduledAt; }
        public void setNewScheduledAt(LocalDateTime newScheduledAt) { this.newScheduledAt = newScheduledAt; }
    }

    public static class StatusUpdateRequest {
        private String newStatus;

        public String getNewStatus() { return newStatus; }
        public void setNewStatus(String newStatus) { this.newStatus = newStatus; }
    }

    /**
     * Create a new appointment.
     * For the patient's first appointment with a doctor, preconsultation questions are automatically added
     * from the doctor's question templates.
     * Returns the created appointment with HTTP 201.
     */
    @PostMapping
    public ResponseEntity<AppointmentDTO> createAppointment(@RequestBody CreateAppointmentRequest request) {
        Appointment created = appointmentService.createAppointment(request.getAppointment());
        AppointmentDTO dto = AppointmentMapper.toDTO(created);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    /**
     * Retrieve all appointments.
     * Returns a list of appointments with HTTP 200.
     */
    @GetMapping
    public ResponseEntity<List<AppointmentDTO>> getAllAppointments() {
        List<Appointment> appointments = appointmentService.getAllAppointments();
        List<AppointmentDTO> dtos = AppointmentMapper.toDTOList(appointments);
        return ResponseEntity.ok(dtos);
    }

    /**
     * Retrieve a single appointment by its ID.
     * Returns HTTP 200 if found, HTTP 404 if not.
     */
    @GetMapping("/{appointmentId}")
    public ResponseEntity<AppointmentDTO> getAppointmentById(@PathVariable Long appointmentId) {
        Optional<Appointment> appointment = appointmentService.getAppointmentById(appointmentId);
        if (appointment.isPresent()) {
            AppointmentDTO dto = AppointmentMapper.toDTO(appointment.get());
            return ResponseEntity.ok(dto);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Delete an appointment by its ID.
     * Returns HTTP 204 if deleted, HTTP 404 if not found.
     */
    @DeleteMapping("/{appointmentId}")
    public ResponseEntity<Void> deleteAppointment(@PathVariable Long appointmentId) {
        Optional<Appointment> appointment = appointmentService.getAppointmentById(appointmentId);
        if (appointment.isPresent()) {
            appointmentService.deleteAppointment(appointmentId);
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Doctor requests to postpone an appointment.
     * Accepts new scheduledAt datetime in request body.
     * Sets the pendingScheduledAt field and notifies the patient.
     * Returns updated appointment with HTTP 200.
     */
    @PatchMapping("/{appointmentId}/postpone")
    public ResponseEntity<AppointmentDTO> requestPostponeAppointment(@PathVariable Long appointmentId, @RequestBody PostponeRequest request) {
        Optional<Appointment> updated = appointmentService.requestPostponeAppointment(appointmentId, request.getNewScheduledAt());
        if (updated.isPresent()) {
            AppointmentDTO dto = AppointmentMapper.toDTO(updated.get());
            return ResponseEntity.ok(dto);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Doctor requests to update appointment status.
     * Accepts new status in request body.
     * Sets pendingStatus field and notifies the patient.
     * Returns updated appointment with HTTP 200.
     */
    @PatchMapping("/{appointmentId}/status")
    public ResponseEntity<AppointmentDTO> requestUpdateStatus(@PathVariable Long appointmentId, @RequestBody StatusUpdateRequest request) {
        Optional<Appointment> updated = appointmentService.requestUpdateStatus(appointmentId, request.getNewStatus());
        if (updated.isPresent()) {
            AppointmentDTO dto = AppointmentMapper.toDTO(updated.get());
            return ResponseEntity.ok(dto);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Patient confirms pending changes.
     * Apply pendingScheduledAt and pendingStatus if any.
     * Returns updated appointment with HTTP 200.
     */
    @PostMapping("/{appointmentId}/confirm")
    public ResponseEntity<AppointmentDTO> confirmAppointmentChange(@PathVariable Long appointmentId) {
        Optional<Appointment> updated = appointmentService.confirmAppointmentChange(appointmentId);
        if (updated.isPresent()) {
            AppointmentDTO dto = AppointmentMapper.toDTO(updated.get());
            return ResponseEntity.ok(dto);
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
package com.medflow.appointmentservice.service;

import com.medflow.appointmentservice.dto.AppointmentBookingRequestDTO;
import com.medflow.appointmentservice.dto.AppointmentResponseDTO;
import com.medflow.appointmentservice.dto.AvailabilityDTO;

import java.util.List;

public interface AppointmentService {
    AppointmentResponseDTO bookAppointment(AppointmentBookingRequestDTO requestDTO);
    AppointmentResponseDTO getAppointmentById(Long id);
    List<AppointmentResponseDTO> getAppointmentsByDoctorId(Long doctorId);
    List<AppointmentResponseDTO> getAppointmentsByPatientId(Long patientId);
    AppointmentResponseDTO cancelAppointment(Long id);
    AppointmentResponseDTO rescheduleAppointment(Long id, AppointmentBookingRequestDTO requestDTO);
    
    AvailabilityDTO addAvailability(AvailabilityDTO availabilityDTO);
    List<AvailabilityDTO> getDoctorAvailability(Long doctorId);
    void deleteAvailability(Long id);
}

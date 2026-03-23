package com.medflow.appointmentservice.service.impl;

import com.medflow.appointmentservice.dto.AppointmentBookingRequestDTO;
import com.medflow.appointmentservice.dto.AppointmentResponseDTO;
import com.medflow.appointmentservice.dto.AvailabilityDTO;
import com.medflow.appointmentservice.entity.Appointment;
import com.medflow.appointmentservice.entity.Availability;
import com.medflow.appointmentservice.entity.enums.AppointmentStatus;
import com.medflow.appointmentservice.exception.ResourceNotFoundException;
import com.medflow.appointmentservice.repository.AppointmentRepository;
import com.medflow.appointmentservice.repository.AvailabilityRepository;
import com.medflow.appointmentservice.service.AppointmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final AvailabilityRepository availabilityRepository;

    @Override
    @Transactional
    public AppointmentResponseDTO bookAppointment(AppointmentBookingRequestDTO requestDTO) {
        // Simple logic for now, in reality we'd check availability table
        Appointment appointment = Appointment.builder()
                .patientId(requestDTO.getPatientId())
                .doctorId(requestDTO.getDoctorId())
                .hospitalId(requestDTO.getHospitalId())
                .appointmentDate(requestDTO.getAppointmentDate())
                .startTime(requestDTO.getStartTime())
                .endTime(requestDTO.getEndTime())
                .type(requestDTO.getType())
                .status(AppointmentStatus.PENDING)
                .reason(requestDTO.getReason())
                .build();
                
        return mapToDTO(appointmentRepository.save(appointment));
    }

    @Override
    public AppointmentResponseDTO getAppointmentById(Long id) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with id: " + id));
        return mapToDTO(appointment);
    }

    @Override
    public List<AppointmentResponseDTO> getAppointmentsByDoctorId(Long doctorId) {
        return appointmentRepository.findByDoctorId(doctorId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<AppointmentResponseDTO> getAppointmentsByPatientId(Long patientId) {
        return appointmentRepository.findByPatientId(patientId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AppointmentResponseDTO cancelAppointment(Long id) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with id: " + id));
        appointment.setStatus(AppointmentStatus.CANCELLED);
        return mapToDTO(appointmentRepository.save(appointment));
    }

    @Override
    @Transactional
    public AppointmentResponseDTO rescheduleAppointment(Long id, AppointmentBookingRequestDTO requestDTO) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with id: " + id));
        
        appointment.setAppointmentDate(requestDTO.getAppointmentDate());
        appointment.setStartTime(requestDTO.getStartTime());
        appointment.setEndTime(requestDTO.getEndTime());
        appointment.setType(requestDTO.getType());
        appointment.setStatus(AppointmentStatus.PENDING); // Resets status
        
        return mapToDTO(appointmentRepository.save(appointment));
    }

    @Override
    @Transactional
    public AvailabilityDTO addAvailability(AvailabilityDTO dto) {
        Availability availability = Availability.builder()
                .doctorId(dto.getDoctorId())
                .dayOfWeek(dto.getDayOfWeek())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .isAvailable(dto.getIsAvailable())
                .build();
                
        Availability saved = availabilityRepository.save(availability);
        
        AvailabilityDTO responseDto = new AvailabilityDTO();
        responseDto.setId(saved.getId());
        responseDto.setDoctorId(saved.getDoctorId());
        responseDto.setDayOfWeek(saved.getDayOfWeek());
        responseDto.setStartTime(saved.getStartTime());
        responseDto.setEndTime(saved.getEndTime());
        responseDto.setIsAvailable(saved.getIsAvailable());
        return responseDto;
    }

    @Override
    public List<AvailabilityDTO> getDoctorAvailability(Long doctorId) {
        return availabilityRepository.findByDoctorId(doctorId).stream()
                .map(a -> {
                    AvailabilityDTO dto = new AvailabilityDTO();
                    dto.setId(a.getId());
                    dto.setDoctorId(a.getDoctorId());
                    dto.setDayOfWeek(a.getDayOfWeek());
                    dto.setStartTime(a.getStartTime());
                    dto.setEndTime(a.getEndTime());
                    dto.setIsAvailable(a.getIsAvailable());
                    return dto;
                }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteAvailability(Long id) {
        availabilityRepository.deleteById(id);
    }

    private AppointmentResponseDTO mapToDTO(Appointment appointment) {
        AppointmentResponseDTO dto = new AppointmentResponseDTO();
        dto.setId(appointment.getId());
        dto.setPatientId(appointment.getPatientId());
        dto.setDoctorId(appointment.getDoctorId());
        dto.setHospitalId(appointment.getHospitalId());
        dto.setAppointmentDate(appointment.getAppointmentDate());
        dto.setStartTime(appointment.getStartTime());
        dto.setEndTime(appointment.getEndTime());
        dto.setType(appointment.getType());
        dto.setStatus(appointment.getStatus());
        dto.setReason(appointment.getReason());
        dto.setCreatedAt(appointment.getCreatedAt());
        dto.setUpdatedAt(appointment.getUpdatedAt());
        return dto;
    }
}

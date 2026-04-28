package com.medflow.appointmentservice.mapper;

import com.medflow.appointmentservice.dto.AppointmentDTO;
import com.medflow.appointmentservice.dto.PreconQuestionDTO;
import com.medflow.appointmentservice.dto.PreconsultationDTO;
import com.medflow.appointmentservice.entity.Appointment;
import com.medflow.appointmentservice.entity.PreconQuestion;
import com.medflow.appointmentservice.entity.Preconsultation;
import com.medflow.appointmentservice.service.UserProfileLookupService;

import java.util.List;
import java.util.stream.Collectors;

public class AppointmentMapper {

    public static AppointmentDTO toDTO(Appointment appointment) {
        if (appointment == null) {
            return null;
        }
        AppointmentDTO dto = new AppointmentDTO();
        dto.setId(appointment.getIdAp());
        dto.setIdAp(appointment.getIdAp());
        dto.setIdPatient(appointment.getIdPatient());
        dto.setIdDoctor(appointment.getIdDoctor());
        dto.setIdLabo(appointment.getIdLabo());
        dto.setType(appointment.getType());
        dto.setStatus(appointment.getStatus());
        dto.setScheduledAt(appointment.getScheduledAt());
        dto.setCreatedAt(appointment.getCreatedAt());
        try {
            dto.setPreconsultation(toDTO(appointment.getPreconsultation()));
        } catch (Exception e) {
            // Lazy loading might fail outside of transaction
            dto.setPreconsultation(null);
        }
        return dto;
    }

    public static AppointmentDTO toDTO(Appointment appointment, UserProfileLookupService lookupService) {
        AppointmentDTO dto = toDTO(appointment);
        if (dto != null && lookupService != null && appointment.getIdPatient() != null) {
            dto.setPatientName(lookupService.getDisplayName(appointment.getIdPatient()));
        }
        return dto;
    }

    public static List<AppointmentDTO> toDTOList(List<Appointment> appointments, UserProfileLookupService lookupService) {
        if (appointments == null) {
            return List.of();
        }
        return appointments.stream()
                .map(a -> toDTO(a, lookupService))
                .collect(Collectors.toList());
    }

    public static PreconsultationDTO toDTO(Preconsultation preconsultation) {
        if (preconsultation == null) {
            return null;
        }
        PreconsultationDTO dto = new PreconsultationDTO();
        dto.setIdP(preconsultation.getIdP());
        dto.setNotes(preconsultation.getNotes());
        dto.setQuestions(preconsultation.getQuestions() != null ?
            preconsultation.getQuestions().stream()
                .map(AppointmentMapper::toDTO)
                .collect(Collectors.toList()) : null);
        return dto;
    }

    public static PreconQuestionDTO toDTO(PreconQuestion preconQuestion) {
        if (preconQuestion == null) {
            return null;
        }
        PreconQuestionDTO dto = new PreconQuestionDTO();
        dto.setId(preconQuestion.getId());
        dto.setOrderIndex(preconQuestion.getOrderIndex());
        dto.setText(preconQuestion.getText());
        dto.setType(preconQuestion.getType() == null ? null : preconQuestion.getType().name());
        dto.setRequired(preconQuestion.getRequired());
        dto.setOptions(preconQuestion.getOptions());
        return dto;
    }

    public static List<AppointmentDTO> toDTOList(List<Appointment> appointments) {
        if (appointments == null) {
            return null;
        }
        return appointments.stream()
            .map(AppointmentMapper::toDTO)
            .collect(Collectors.toList());
    }
}
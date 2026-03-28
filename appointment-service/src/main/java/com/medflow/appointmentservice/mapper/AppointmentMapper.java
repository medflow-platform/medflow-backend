package com.medflow.appointmentservice.mapper;

import com.medflow.appointmentservice.dto.AppointmentDTO;
import com.medflow.appointmentservice.dto.PreconQuestionDTO;
import com.medflow.appointmentservice.dto.PreconsultationDTO;
import com.medflow.appointmentservice.entity.Appointment;
import com.medflow.appointmentservice.entity.PreconQuestion;
import com.medflow.appointmentservice.entity.Preconsultation;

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
        dto.setPreconsultation(toDTO(appointment.getPreconsultation()));
        return dto;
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
        dto.setQuestion(preconQuestion.getQuestion());
        dto.setResponse(preconQuestion.getResponse());
        dto.setPatientId(preconQuestion.getPatientId());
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
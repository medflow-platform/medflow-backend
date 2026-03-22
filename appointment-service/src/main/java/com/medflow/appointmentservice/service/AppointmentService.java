package com.medflow.appointmentservice.service;

import com.medflow.appointmentservice.entity.Appointment;
import com.medflow.appointmentservice.entity.PreconQuestion;
import com.medflow.appointmentservice.entity.Preconsultation;
import com.medflow.appointmentservice.entity.PreconQuestionTemplate;
import com.medflow.appointmentservice.repository.AppointmentRepository;
import com.medflow.appointmentservice.repository.PreconQuestionTemplateRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AppointmentService {

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PreconQuestionTemplateRepository preconQuestionTemplateRepository;

    @Transactional
    public Appointment createAppointment(Appointment appointment) {
        // Set createdAt to current date/time
        appointment.setCreatedAt(LocalDateTime.now());

        // Check if this is the patient's first appointment with the doctor
        boolean isFirstAppointment = !appointmentRepository.existsByIdPatientAndIdDoctor(appointment.getIdPatient(), appointment.getIdDoctor());

        if (isFirstAppointment) {
            // Fetch doctor-defined question templates
            List<PreconQuestionTemplate> templates = preconQuestionTemplateRepository.findByDoctorId(appointment.getIdDoctor());

            if (templates != null && !templates.isEmpty()) {
                // Create Preconsultation
                Preconsultation preconsultation = new Preconsultation();
                preconsultation.setNotes(""); // Default notes

                // Create PreconQuestions from templates
                List<PreconQuestion> questions = templates.stream()
                    .map(template -> {
                        PreconQuestion pq = new PreconQuestion();
                        pq.setQuestion(template.getQuestion());
                        pq.setResponse(""); // Default empty response - patient will fill this
                        pq.setPatientId(appointment.getIdPatient());
                        pq.setPreconsultation(preconsultation);
                        return pq;
                    })
                    .collect(Collectors.toList());

                preconsultation.setQuestions(questions);

                // Attach to appointment
                appointment.setPreconsultation(preconsultation);
            }
        }

        // Save and return
        return appointmentRepository.save(appointment);
    }

    public List<Appointment> getAllAppointments() {
        return appointmentRepository.findAll();
    }

    public Optional<Appointment> getAppointmentById(Long appointmentId) {
        if (appointmentId != null) {
            return appointmentRepository.findById(appointmentId);
        }
        return Optional.empty();
    }

    @Transactional
    public void deleteAppointment(Long appointmentId) {
        if (appointmentId != null) {
            appointmentRepository.deleteById(appointmentId);
        }
    }

    // Doctor requests to update status - sets pending
    @Transactional
    public Optional<Appointment> requestUpdateStatus(Long appointmentId, String newStatus) {
        if (appointmentId == null) {
            return Optional.empty();
        }
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();
            appointment.setPendingStatus(newStatus);
            appointment.setAwaitingPatientConfirmation(true);
            notifyPatient(appointment);
            return Optional.of(appointmentRepository.save(appointment));
        }
        return Optional.empty();
    }

    // Doctor requests to postpone - sets pending
    @Transactional
    public Optional<Appointment> requestPostponeAppointment(Long appointmentId, LocalDateTime newScheduledAt) {
        if (appointmentId == null) {
            return Optional.empty();
        }
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();
            appointment.setPendingScheduledAt(newScheduledAt);
            appointment.setAwaitingPatientConfirmation(true);
            notifyPatient(appointment);
            return Optional.of(appointmentRepository.save(appointment));
        }
        return Optional.empty();
    }

    // Patient confirms the change
    @Transactional
    public Optional<Appointment> confirmAppointmentChange(Long appointmentId) {
        if (appointmentId == null) {
            return Optional.empty();
        }
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();
            if (appointment.isAwaitingPatientConfirmation()) {
                // Apply pending changes
                if (appointment.getPendingScheduledAt() != null) {
                    appointment.setScheduledAt(appointment.getPendingScheduledAt());
                    appointment.setPendingScheduledAt(null);
                }
                if (appointment.getPendingStatus() != null) {
                    appointment.setStatus(appointment.getPendingStatus());
                    appointment.setPendingStatus(null);
                }
                appointment.setAwaitingPatientConfirmation(false);
                return Optional.of(appointmentRepository.save(appointment));
            }
        }
        return Optional.empty();
    }

    // Stub method for patient notification
    private void notifyPatient(Appointment appointment) {
        // TODO: Implement actual notification logic (e.g., email, push notification)
        System.out.println("Notifying patient for appointment ID: " + appointment.getIdAp() + " about pending changes.");
    }
}
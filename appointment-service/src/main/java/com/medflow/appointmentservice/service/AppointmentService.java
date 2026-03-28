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
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AppointmentService {

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PreconQuestionTemplateRepository preconQuestionTemplateRepository;

    @Autowired
    private AppointmentNotificationService appointmentNotificationService;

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

    public List<Appointment> getAppointmentsByPatientId(UUID patientId) {
        if (patientId == null) {
            return List.of();
        }
        return appointmentRepository.findByIdPatient(patientId);
    }

    public Optional<Appointment> getAppointmentById(Long appointmentId) {
        if (appointmentId != null) {
            return appointmentRepository.findById(appointmentId);
        }
        return Optional.empty();
    }

    public boolean isFirstAppointment(UUID patientId, UUID doctorId) {
        if (patientId == null) {
            return false;
        }
        if (doctorId != null) {
            return !appointmentRepository.existsByIdPatientAndIdDoctor(patientId, doctorId);
        }
        return !appointmentRepository.existsByIdPatient(patientId);
    }

    @Transactional
    public void deleteAppointment(Long appointmentId) {
        throw new UnsupportedOperationException("Direct delete is disabled. Use cancellation request flow.");
    }

    @Transactional
    public Optional<Appointment> requestCancellation(Long appointmentId, String requestedBy) {
        if (appointmentId == null || requestedBy == null) {
            return Optional.empty();
        }

        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isEmpty()) {
            return Optional.empty();
        }

        Appointment appointment = optionalAppointment.get();
        String normalized = requestedBy.trim().toUpperCase();
        appointment.setPendingStatus("CANCELLED");

        if ("DOCTOR".equals(normalized)) {
            appointment.setAwaitingPatientConfirmation(true);
            appointment.setAwaitingDoctorConfirmation(false);
            notifyPatient(appointment, "CANCELLATION_REQUESTED_BY_DOCTOR", "Doctor requested appointment cancellation. Please confirm.");
            return Optional.of(appointmentRepository.save(appointment));
        }

        if ("PATIENT".equals(normalized)) {
            appointment.setAwaitingDoctorConfirmation(true);
            appointment.setAwaitingPatientConfirmation(false);
            notifyDoctor(appointment, "CANCELLATION_REQUESTED_BY_PATIENT", "Patient requested appointment cancellation. Please confirm.");
            return Optional.of(appointmentRepository.save(appointment));
        }

        return Optional.empty();
    }

    @Transactional
    public Optional<Appointment> confirmCancellationByPatient(Long appointmentId) {
        if (appointmentId == null) {
            return Optional.empty();
        }

        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();
            if (appointment.isAwaitingPatientConfirmation() && "CANCELLED".equalsIgnoreCase(appointment.getPendingStatus())) {
                appointment.setStatus("CANCELLED");
                appointment.setPendingStatus(null);
                appointment.setAwaitingPatientConfirmation(false);
                appointment.setAwaitingDoctorConfirmation(false);
                appointment.setPendingScheduledAt(null);
                notifyDoctor(appointment, "CANCELLATION_CONFIRMED_BY_PATIENT", "Patient confirmed cancellation request.");
                return Optional.of(appointmentRepository.save(appointment));
            }
        }
        return Optional.empty();
    }

    @Transactional
    public Optional<Appointment> confirmCancellationByDoctor(Long appointmentId) {
        if (appointmentId == null) {
            return Optional.empty();
        }

        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();
            if (appointment.isAwaitingDoctorConfirmation() && "CANCELLED".equalsIgnoreCase(appointment.getPendingStatus())) {
                appointment.setStatus("CANCELLED");
                appointment.setPendingStatus(null);
                appointment.setAwaitingDoctorConfirmation(false);
                appointment.setAwaitingPatientConfirmation(false);
                appointment.setPendingScheduledAt(null);
                notifyPatient(appointment, "CANCELLATION_CONFIRMED_BY_DOCTOR", "Doctor confirmed cancellation request.");
                return Optional.of(appointmentRepository.save(appointment));
            }
        }
        return Optional.empty();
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
            notifyPatient(appointment, "STATUS_CHANGE_REQUESTED_BY_DOCTOR", "Doctor requested a status change. Please confirm.");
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
            appointment.setAwaitingDoctorConfirmation(false);
            notifyPatient(appointment, "POSTPONE_REQUESTED_BY_DOCTOR", "Doctor requested to postpone this appointment. Please confirm.");
            return Optional.of(appointmentRepository.save(appointment));
        }
        return Optional.empty();
    }

    // patient requests to postpone - sets pending
    @Transactional
    public Optional<Appointment> requestPatientPostponeAppointment(Long appointmentId, LocalDateTime newScheduledAt) {
        if (appointmentId == null) {
            return Optional.empty();
        }
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();
            appointment.setPendingScheduledAt(newScheduledAt);
            appointment.setAwaitingDoctorConfirmation(true);
            appointment.setAwaitingPatientConfirmation(false);
            notifyDoctor(appointment, "POSTPONE_REQUESTED_BY_PATIENT", "Patient requested to postpone this appointment. Please confirm.");
            return Optional.of(appointmentRepository.save(appointment));
        }
        return Optional.empty();
    }

    // Doctor confirms the change for the patient postpone
    @Transactional
    public Optional<Appointment> confirmPatientPostponeByDoctor(Long appointmentId) {
        if (appointmentId == null) {
            return Optional.empty();
        }
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();
            if (appointment.isAwaitingDoctorConfirmation()) {
                boolean changed = false;
                boolean hadPendingScheduledAt = appointment.getPendingScheduledAt() != null;
                boolean hadPendingStatus = appointment.getPendingStatus() != null;

                if (appointment.getPendingScheduledAt() != null) {
                    appointment.setScheduledAt(appointment.getPendingScheduledAt());
                    appointment.setPendingScheduledAt(null);
                    changed = true;
                }

                if (appointment.getPendingStatus() != null) {
                    appointment.setStatus(appointment.getPendingStatus());
                    if ("CANCELLED".equalsIgnoreCase(appointment.getPendingStatus())) {
                        appointment.setPendingScheduledAt(null);
                    }
                    appointment.setPendingStatus(null);
                    changed = true;
                }

                if (changed) {
                    appointment.setAwaitingDoctorConfirmation(false);
                    appointment.setAwaitingPatientConfirmation(false);

                    if ("CANCELLED".equalsIgnoreCase(appointment.getStatus())) {
                        notifyPatient(appointment, "CANCELLATION_CONFIRMED_BY_DOCTOR", "Doctor confirmed cancellation request.");
                    } else if (hadPendingScheduledAt && !hadPendingStatus) {
                        notifyPatient(appointment, "POSTPONE_CONFIRMED_BY_DOCTOR", "Doctor confirmed your postpone request.");
                    } else {
                        notifyPatient(appointment, "CHANGE_CONFIRMED_BY_DOCTOR", "Doctor confirmed your pending request.");
                    }

                    return Optional.of(appointmentRepository.save(appointment));
                }
            }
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
                appointment.setAwaitingDoctorConfirmation(false);
                notifyDoctor(appointment, "CHANGE_CONFIRMED_BY_PATIENT", "Patient confirmed your pending appointment change.");
                return Optional.of(appointmentRepository.save(appointment));
            }
        }
        return Optional.empty();
    }

    private void notifyPatient(Appointment appointment, String eventType, String message) {
        appointmentNotificationService.sendNotification(
                appointment.getIdPatient(),
                "PATIENT",
                eventType,
                message,
                appointment
        );
    }

    private void notifyDoctor(Appointment appointment, String eventType, String message) {
        appointmentNotificationService.sendNotification(
                appointment.getIdDoctor(),
                "DOCTOR",
                eventType,
                message,
                appointment
        );
    }
}
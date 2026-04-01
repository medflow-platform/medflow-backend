package com.medflow.appointmentservice.service;

import com.medflow.appointmentservice.entity.Appointment;
import com.medflow.appointmentservice.repository.AppointmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.medflow.appointmentservice.dto.DoctorPatientSummaryDTO;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AppointmentService {

    private static final String STATUS_PENDING_DOCTOR_CONFIRMATION = "PENDING_DOCTOR_CONFIRMATION";
    private static final String STATUS_PENDING_PATIENT_CONFIRMATION = "PENDING_PATIENT_CONFIRMATION";
    private static final String STATUS_SCHEDULED = "SCHEDULED";
    private static final String STATUS_REJECTED_BY_DOCTOR = "REJECTED_BY_DOCTOR";
    private static final String STATUS_REJECTED_BY_PATIENT = "REJECTED_BY_PATIENT";
    private static final DateTimeFormatter APPOINTMENT_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a", Locale.ENGLISH);

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private AppointmentNotificationService appointmentNotificationService;

    @Autowired
    private UserProfileLookupService userProfileLookupService;

    @Transactional
    public Appointment createAppointment(Appointment appointment) {
        return createAppointment(appointment, "PATIENT");
    }

    @Transactional
    public Appointment createAppointment(Appointment appointment, String createdByRole) {
        appointment.setCreatedAt(LocalDateTime.now());
        boolean isDoctor = "DOCTOR".equalsIgnoreCase(createdByRole);
        if (isDoctor) {
            appointment.setStatus(STATUS_PENDING_PATIENT_CONFIRMATION);
            appointment.setAwaitingPatientConfirmation(true);
            appointment.setAwaitingDoctorConfirmation(false);
        } else {
            appointment.setStatus(STATUS_PENDING_DOCTOR_CONFIRMATION);
            appointment.setAwaitingDoctorConfirmation(true);
            appointment.setAwaitingPatientConfirmation(false);
        }
        appointment.setPendingScheduledAt(null);
        appointment.setPendingStatus(null);

        Appointment saved = appointmentRepository.save(appointment);

        if (isDoctor) {
            notifyPatient(
                    saved,
                    "APPOINTMENT_CREATED_BY_DOCTOR",
                    buildAppointmentConfirmationMessage(saved)
            );
        } else {
            notifyDoctor(
                    saved,
                    "APPOINTMENT_REQUESTED_BY_PATIENT",
                    buildInitialAppointmentRequestMessage(saved)
            );
        }
        return saved;
    }

    @Transactional
    public Optional<Appointment> respondToPatientRequest(Long appointmentId, boolean accept) {
        if (appointmentId == null) {
            return Optional.empty();
        }

        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isEmpty()) {
            return Optional.empty();
        }

        Appointment appointment = optionalAppointment.get();
        if (!STATUS_PENDING_PATIENT_CONFIRMATION.equalsIgnoreCase(appointment.getStatus())) {
            return Optional.empty();
        }

        appointment.setAwaitingPatientConfirmation(false);
        appointment.setAwaitingDoctorConfirmation(false);
        appointment.setPendingScheduledAt(null);
        appointment.setPendingStatus(null);

        if (accept) {
            appointment.setStatus(STATUS_SCHEDULED);
            notifyDoctor(
                    appointment,
                    "APPOINTMENT_CONFIRMED_BY_PATIENT",
                    "Patient confirmed your appointment scheduled for " + formatDateTime(appointment.getScheduledAt()) + "."
            );
        } else {
            appointment.setStatus(STATUS_REJECTED_BY_PATIENT);
            notifyDoctor(
                    appointment,
                    "APPOINTMENT_DECLINED_BY_PATIENT",
                    "Patient declined your appointment request."
            );
        }

        return Optional.of(appointmentRepository.save(appointment));
    }

    @Transactional
    public Optional<Appointment> respondToInitialRequestByDoctor(Long appointmentId, boolean accept) {
        if (appointmentId == null) {
            return Optional.empty();
        }

        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isEmpty()) {
            return Optional.empty();
        }

        Appointment appointment = optionalAppointment.get();
        if (!STATUS_PENDING_DOCTOR_CONFIRMATION.equalsIgnoreCase(appointment.getStatus())) {
            return Optional.empty();
        }

        appointment.setAwaitingDoctorConfirmation(false);
        appointment.setAwaitingPatientConfirmation(false);
        appointment.setPendingScheduledAt(null);
        appointment.setPendingStatus(null);

        if (accept) {
            appointment.setStatus(STATUS_SCHEDULED);
            notifyPatient(
                    appointment,
                    "APPOINTMENT_REQUEST_ACCEPTED_BY_DOCTOR",
                    "Doctor accepted your appointment request. It has been added to the schedule."
            );
        } else {
            appointment.setStatus(STATUS_REJECTED_BY_DOCTOR);
            notifyPatient(
                    appointment,
                    "APPOINTMENT_REQUEST_REJECTED_BY_DOCTOR",
                    "Doctor refused your appointment request."
            );
        }

        return Optional.of(appointmentRepository.save(appointment));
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

    public List<Appointment> getScheduledAppointmentsByDoctorId(UUID doctorId) {
        if (doctorId == null) {
            return List.of();
        }
        return appointmentRepository.findByIdDoctorAndStatusOrderByScheduledAtAsc(doctorId, STATUS_SCHEDULED);
    }

    public List<DoctorPatientSummaryDTO> getDoctorPatients(UUID doctorId) {
        if (doctorId == null) {
            return List.of();
        }
        List<Object[]> rows = appointmentRepository.findPatientSummariesByDoctorId(doctorId);
        List<DoctorPatientSummaryDTO> result = new ArrayList<>();
        for (Object[] row : rows) {
            UUID patientId = (UUID) row[0];
            LocalDateTime lastVisit = (LocalDateTime) row[1];
            long total = ((Number) row[2]).longValue();
            String name = userProfileLookupService.getDisplayName(patientId);
            result.add(new DoctorPatientSummaryDTO(patientId, name, lastVisit, total));
        }
        return result;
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

    @Transactional
    public Optional<Appointment> rejectPatientPostponeByDoctor(Long appointmentId, LocalDateTime alternativeScheduledAt) {
        if (appointmentId == null || alternativeScheduledAt == null) {
            return Optional.empty();
        }
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();
            if (appointment.isAwaitingDoctorConfirmation() && appointment.getPendingScheduledAt() != null) {
                appointment.setPendingScheduledAt(alternativeScheduledAt);
                appointment.setAwaitingDoctorConfirmation(false);
                appointment.setAwaitingPatientConfirmation(true);
                notifyPatient(
                        appointment,
                        "POSTPONE_REJECTED_BY_DOCTOR_WITH_ALTERNATIVE",
                        "Doctor rejected your postpone request and proposed an alternative time. Please confirm or cancel."
                );
                return Optional.of(appointmentRepository.save(appointment));
            }
        }
        return Optional.empty();
    }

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

    @Transactional
    public Optional<Appointment> confirmAppointmentChange(Long appointmentId) {
        if (appointmentId == null) {
            return Optional.empty();
        }
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isPresent()) {
            Appointment appointment = optionalAppointment.get();
            if (appointment.isAwaitingPatientConfirmation()) {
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

    private String buildInitialAppointmentRequestMessage(Appointment appointment) {
        String appointmentType = appointment.getType() == null || appointment.getType().isBlank()
                ? "appointment"
                : appointment.getType().trim().replace('_', ' ').toLowerCase(Locale.ENGLISH);

        String scheduledAt = appointment.getScheduledAt() == null
                ? "an unspecified time"
                : appointment.getScheduledAt().format(APPOINTMENT_TIME_FORMATTER);

        return "Patient requested a " + appointmentType + " appointment for " + scheduledAt + ". Please accept or refuse.";
    }

    private String buildAppointmentConfirmationMessage(Appointment appointment) {
        String appointmentType = appointment.getType() == null || appointment.getType().isBlank()
                ? "appointment"
                : appointment.getType().trim().replace('_', ' ').toLowerCase(Locale.ENGLISH);

        String scheduledAt = appointment.getScheduledAt() == null
                ? "an unspecified time"
                : appointment.getScheduledAt().format(APPOINTMENT_TIME_FORMATTER);

        return "Doctor has created a " + appointmentType + " appointment for " + scheduledAt + ". Please confirm or decline.";
    }

    private String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "an unspecified time";
        }
        return dateTime.format(APPOINTMENT_TIME_FORMATTER);
    }
}
package com.medflow.medflow.service.strategy;

import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.dto.RegisterPatientRequest;
import com.medflow.medflow.entity.PatientProfile;
import com.medflow.medflow.entity.Role;
import com.medflow.medflow.entity.User;
import org.springframework.stereotype.Component;

@Component
public class PatientProfileStrategy implements ProfileStrategy {
    @Override
    public void createProfile(User user, BaseRegisterRequest request) {
        RegisterPatientRequest patientRequest = (RegisterPatientRequest) request;
        var profile = PatientProfile.builder()
                .user(user)
                .firstName(patientRequest.getFirstName())
                .lastName(patientRequest.getLastName())
                .dateOfBirth(patientRequest.getDateOfBirth())
                .gender(patientRequest.getGender())
                .bloodType(patientRequest.getBloodType())
                .allergies(patientRequest.getAllergies())
                .chronicDiseases(patientRequest.getChronicDiseases())
                .height(patientRequest.getHeight())
                .weight(patientRequest.getWeight())
                .emergencyContactName(patientRequest.getEmergencyContactName())
                .emergencyContactPhone(patientRequest.getEmergencyContactPhone())
                .insuranceId(patientRequest.getInsuranceId())
                .primaryDoctorId(patientRequest.getPrimaryDoctorId())
                .build();
        user.setPatientProfile(profile);
    }

    @Override
    public Role getRole() {
        return Role.PATIENT;
    }
}

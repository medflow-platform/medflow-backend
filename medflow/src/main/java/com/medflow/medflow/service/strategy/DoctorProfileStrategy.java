package com.medflow.medflow.service.strategy;

import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.dto.RegisterDoctorRequest;
import com.medflow.medflow.entity.DoctorProfile;
import com.medflow.medflow.entity.Role;
import com.medflow.medflow.entity.User;
import org.springframework.stereotype.Component;

@Component
public class DoctorProfileStrategy implements ProfileStrategy {
    @Override
    public void createProfile(User user, BaseRegisterRequest request) {
        RegisterDoctorRequest doctorRequest = (RegisterDoctorRequest) request;
        var profile = DoctorProfile.builder()
                .user(user)
                .firstName(doctorRequest.getFirstName())
                .lastName(doctorRequest.getLastName())
                .specialization(doctorRequest.getSpecialization())
                .licenseNumber(doctorRequest.getLicenseNumber())
                .yearsOfExperience(doctorRequest.getYearsOfExperience())
                .consultationFee(doctorRequest.getConsultationFee())
                .biography(doctorRequest.getBiography())
                .hospitalId(doctorRequest.getHospitalId())
                .availabilitySchedule(doctorRequest.getAvailabilitySchedule())
                .build();
        user.setDoctorProfile(profile);
    }

    @Override
    public Role getRole() {
        return Role.DOCTOR;
    }
}

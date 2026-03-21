package com.medflow.userservice.service.strategy;

import com.medflow.userservice.dto.BaseRegisterRequest;
import com.medflow.userservice.dto.RegisterDoctorRequest;
import com.medflow.userservice.entity.DoctorProfile;
import com.medflow.userservice.entity.Role;
import com.medflow.userservice.entity.User;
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
                .isverifiedByAdmin(false)
                .build();
        user.setDoctorProfile(profile);
    }

    @Override
    public Role getRole() {
        return Role.DOCTOR;
    }
}

package com.medflow.medflow.service.strategy;

import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.dto.RegisterLaboratoryRequest;
import com.medflow.medflow.entity.LaboratoryProfile;
import com.medflow.medflow.entity.Role;
import com.medflow.medflow.entity.User;
import org.springframework.stereotype.Component;

@Component
public class LaboratoryProfileStrategy implements ProfileStrategy {
    @Override
    public void createProfile(User user, BaseRegisterRequest request) {
        RegisterLaboratoryRequest labRequest = (RegisterLaboratoryRequest) request;
        var profile = LaboratoryProfile.builder()
                .user(user)
                .labName(labRequest.getLabName())
                .registrationNumber(labRequest.getRegistrationNumber())
                .address(labRequest.getAddress())
                .accreditation(labRequest.getAccreditation())
                .openingHours(labRequest.getOpeningHours())
                .servicesOffered(labRequest.getServicesOffered())
                .supportedTests(labRequest.getSupportedTests())
                .build();
        user.setLaboratoryProfile(profile);
    }

    @Override
    public Role getRole() {
        return Role.LABO;
    }
}

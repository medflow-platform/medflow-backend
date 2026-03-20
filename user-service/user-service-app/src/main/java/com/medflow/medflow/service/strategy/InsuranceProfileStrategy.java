package com.medflow.medflow.service.strategy;

import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.dto.RegisterInsuranceRequest;
import com.medflow.medflow.entity.InsuranceProfile;
import com.medflow.medflow.entity.Role;
import com.medflow.medflow.entity.User;
import org.springframework.stereotype.Component;

@Component
public class InsuranceProfileStrategy implements ProfileStrategy {
    @Override
    public void createProfile(User user, BaseRegisterRequest request) {
        RegisterInsuranceRequest insuranceRequest = (RegisterInsuranceRequest) request;
        var profile = InsuranceProfile.builder()
                .user(user)
                .companyName(insuranceRequest.getCompanyName())
                .registrationNumber(insuranceRequest.getRegistrationNumber())
                .address(insuranceRequest.getAddress())
                .phone(insuranceRequest.getPhone())
                .email(insuranceRequest.getEmail())
                .coverageTypes(insuranceRequest.getCoverageTypes())
                .claimProcessDescription(insuranceRequest.getClaimProcessDescription())
                .build();
        user.setInsuranceProfile(profile);
    }

    @Override
    public Role getRole() {
        return Role.INSURANCE;
    }
}

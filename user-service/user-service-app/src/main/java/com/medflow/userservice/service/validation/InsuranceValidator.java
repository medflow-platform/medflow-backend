package com.medflow.userservice.service.validation;

import com.medflow.userservice.dto.BaseUserRequest;
import com.medflow.userservice.dto.InsuranceRequest;
import com.medflow.userservice.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class InsuranceValidator implements RegistrationValidator {
    @Override
    public void validate(BaseUserRequest request) {
        InsuranceRequest insuranceRequest = (InsuranceRequest) request;
        if (insuranceRequest.getCompanyName() == null || insuranceRequest.getCompanyName().isBlank()) {
            throw new IllegalArgumentException("Company name is required for insurance providers");
        }
        if (insuranceRequest.getRegistrationNumber() == null || insuranceRequest.getRegistrationNumber().isBlank()) {
            throw new IllegalArgumentException("Registration number is required for insurance providers");
        }
    }

    @Override
    public Role getRole() {
        return Role.INSURANCE;
    }
}

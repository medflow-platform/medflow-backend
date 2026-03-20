package com.medflow.medflow.service.validation;

import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.dto.RegisterInsuranceRequest;
import com.medflow.medflow.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class InsuranceValidator implements RegistrationValidator {
    @Override
    public void validate(BaseRegisterRequest request) {
        RegisterInsuranceRequest insuranceRequest = (RegisterInsuranceRequest) request;
        if (insuranceRequest.getRegistrationNumber() == null || insuranceRequest.getRegistrationNumber().isBlank()) {
            throw new IllegalArgumentException("Registration number is required for insurance companies");
        }
        if (insuranceRequest.getCompanyName() == null || insuranceRequest.getCompanyName().isBlank()) {
            throw new IllegalArgumentException("Company name is required for insurance");
        }
    }

    @Override
    public Role getRole() {
        return Role.INSURANCE;
    }
}

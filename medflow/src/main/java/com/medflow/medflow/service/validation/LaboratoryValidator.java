package com.medflow.medflow.service.validation;

import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.dto.RegisterLaboratoryRequest;
import com.medflow.medflow.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class LaboratoryValidator implements RegistrationValidator {
    @Override
    public void validate(BaseRegisterRequest request) {
        RegisterLaboratoryRequest labRequest = (RegisterLaboratoryRequest) request;
        if (labRequest.getRegistrationNumber() == null || labRequest.getRegistrationNumber().isBlank()) {
            throw new IllegalArgumentException("Registration number is required for laboratories");
        }
        if (labRequest.getLabName() == null || labRequest.getLabName().isBlank()) {
            throw new IllegalArgumentException("Laboratory name is required");
        }
    }

    @Override
    public Role getRole() {
        return Role.LABO;
    }
}

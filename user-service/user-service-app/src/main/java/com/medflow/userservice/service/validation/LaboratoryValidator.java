package com.medflow.userservice.service.validation;

import com.medflow.userservice.dto.BaseRegisterRequest;
import com.medflow.userservice.dto.RegisterLaboratoryRequest;
import com.medflow.userservice.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class LaboratoryValidator implements RegistrationValidator {
    @Override
    public void validate(BaseRegisterRequest request) {
        if (!(request instanceof RegisterLaboratoryRequest labRequest)) {
            throw new IllegalArgumentException("Invalid request type for LABO role");
        }
        if (labRequest.getLabName() == null || labRequest.getLabName().isBlank()) {
            throw new IllegalArgumentException("Lab name is required for laboratories");
        }
        if (labRequest.getRegistrationNumber() == null || labRequest.getRegistrationNumber().isBlank()) {
            throw new IllegalArgumentException("Registration number is required for laboratories");
        }
    }

    @Override
    public Role getRole() {
        return Role.LABO;
    }
}

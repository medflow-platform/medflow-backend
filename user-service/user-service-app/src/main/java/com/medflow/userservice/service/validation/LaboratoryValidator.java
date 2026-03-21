package com.medflow.userservice.service.validation;

import com.medflow.userservice.dto.BaseUserRequest;
import com.medflow.userservice.dto.LaboratoryRequest;
import com.medflow.userservice.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class LaboratoryValidator implements RegistrationValidator {
    @Override
    public void validate(BaseUserRequest request) {
        LaboratoryRequest labRequest = (LaboratoryRequest) request;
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

package com.medflow.userservice.service.validation;

import com.medflow.userservice.dto.BaseUserRequest;
import com.medflow.userservice.dto.HospitalRequest;
import com.medflow.userservice.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class HospitalValidator implements RegistrationValidator {
    @Override
    public void validate(BaseUserRequest request) {
        HospitalRequest hospitalRequest = (HospitalRequest) request;
        if (hospitalRequest.getRegistrationNumber() == null || hospitalRequest.getRegistrationNumber().isBlank()) {
            throw new IllegalArgumentException("Registration number is required for hospitals");
        }
        if (hospitalRequest.getName() == null || hospitalRequest.getName().isBlank()) {
            throw new IllegalArgumentException("Hospital name is required");
        }
    }

    @Override
    public Role getRole() {
        return Role.HOSPITAL;
    }
}

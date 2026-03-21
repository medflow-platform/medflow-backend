package com.medflow.userservice.service.validation;

import com.medflow.userservice.dto.BaseRegisterRequest;
import com.medflow.userservice.dto.RegisterHospitalRequest;
import com.medflow.userservice.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class HospitalValidator implements RegistrationValidator {
    @Override
    public void validate(BaseRegisterRequest request) {
        if (!(request instanceof RegisterHospitalRequest hospitalRequest)) {
            throw new IllegalArgumentException("Invalid request type for HOSPITAL role");
        }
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

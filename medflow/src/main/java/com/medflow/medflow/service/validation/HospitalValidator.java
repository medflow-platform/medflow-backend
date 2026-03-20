package com.medflow.medflow.service.validation;

import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.dto.RegisterHospitalRequest;
import com.medflow.medflow.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class HospitalValidator implements RegistrationValidator {
    @Override
    public void validate(BaseRegisterRequest request) {
        RegisterHospitalRequest hospitalRequest = (RegisterHospitalRequest) request;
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

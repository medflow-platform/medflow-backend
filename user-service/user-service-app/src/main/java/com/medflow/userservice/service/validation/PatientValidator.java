package com.medflow.userservice.service.validation;

import com.medflow.userservice.dto.BaseRegisterRequest;
import com.medflow.userservice.dto.RegisterPatientRequest;
import com.medflow.userservice.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class PatientValidator implements RegistrationValidator {
    @Override
    public void validate(BaseRegisterRequest request) {
        if (!(request instanceof RegisterPatientRequest patientRequest)) {
            throw new IllegalArgumentException("Invalid request type for PATIENT role");
        }
        if (patientRequest.getDateOfBirth() == null) {
            throw new IllegalArgumentException("Date of birth is required for patients");
        }
    }

    @Override
    public Role getRole() {
        return Role.PATIENT;
    }
}

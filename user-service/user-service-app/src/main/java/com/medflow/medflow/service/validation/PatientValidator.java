package com.medflow.medflow.service.validation;

import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.dto.RegisterPatientRequest;
import com.medflow.medflow.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class PatientValidator implements RegistrationValidator {
    @Override
    public void validate(BaseRegisterRequest request) {
        RegisterPatientRequest patientRequest = (RegisterPatientRequest) request;
        if (patientRequest.getDateOfBirth() == null) {
            throw new IllegalArgumentException("Date of birth is required for patients");
        }
    }

    @Override
    public Role getRole() {
        return Role.PATIENT;
    }
}

package com.medflow.medflow.service.validation;

import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.dto.RegisterDoctorRequest;
import com.medflow.medflow.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class DoctorValidator implements RegistrationValidator {
    @Override
    public void validate(BaseRegisterRequest request) {
        RegisterDoctorRequest doctorRequest = (RegisterDoctorRequest) request;
        if (doctorRequest.getLicenseNumber() == null || doctorRequest.getLicenseNumber().isBlank()) {
            throw new IllegalArgumentException("License number is required for doctors");
        }
        if (doctorRequest.getSpecialization() == null || doctorRequest.getSpecialization().isBlank()) {
            throw new IllegalArgumentException("Specialization is required for doctors");
        }
    }

    @Override
    public Role getRole() {
        return Role.DOCTOR;
    }
}

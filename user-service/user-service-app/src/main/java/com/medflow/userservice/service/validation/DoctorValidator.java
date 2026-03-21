package com.medflow.userservice.service.validation;

import com.medflow.userservice.dto.BaseUserRequest;
import com.medflow.userservice.dto.DoctorRequest;
import com.medflow.userservice.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class DoctorValidator implements RegistrationValidator {
    @Override
    public void validate(BaseUserRequest request) {
        DoctorRequest doctorRequest = (DoctorRequest) request;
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

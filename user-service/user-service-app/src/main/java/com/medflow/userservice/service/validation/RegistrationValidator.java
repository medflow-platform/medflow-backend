package com.medflow.userservice.service.validation;

import com.medflow.userservice.dto.BaseRegisterRequest;
import com.medflow.userservice.entity.Role;

public interface RegistrationValidator {
    void validate(BaseRegisterRequest request);
    Role getRole();
}

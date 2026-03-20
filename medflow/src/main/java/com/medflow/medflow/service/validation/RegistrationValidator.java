package com.medflow.medflow.service.validation;

import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.entity.Role;

public interface RegistrationValidator {
    void validate(BaseRegisterRequest request);
    Role getRole();
}

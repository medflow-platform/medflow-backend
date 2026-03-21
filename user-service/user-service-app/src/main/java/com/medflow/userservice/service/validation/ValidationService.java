package com.medflow.userservice.service.validation;

import com.medflow.userservice.dto.BaseRegisterRequest;
import com.medflow.userservice.entity.Role;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ValidationService {

    private final Map<Role, RegistrationValidator> validators;

    public ValidationService(List<RegistrationValidator> validatorList) {
        validators = validatorList.stream()
                .collect(Collectors.toMap(RegistrationValidator::getRole, Function.identity()));
    }

    public void validate(BaseRegisterRequest request) {
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password is required");
        }

        Role role = request.getRole();
        if (role != null && validators.containsKey(role)) {
            validators.get(role).validate(request);
        }
    }
}

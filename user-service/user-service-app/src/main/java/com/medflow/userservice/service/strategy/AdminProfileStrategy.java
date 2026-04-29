package com.medflow.userservice.service.strategy;

import com.medflow.userservice.dto.BaseUserRequest;
import com.medflow.userservice.entity.Role;
import com.medflow.userservice.entity.User;
import org.springframework.stereotype.Component;

@Component
public class AdminProfileStrategy implements ProfileStrategy {

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    @Override
    public void createProfile(User user, BaseUserRequest request) {
        user.setSetupCompleted(true);
    }
}
package com.medflow.userservice.service.strategy;

import com.medflow.userservice.dto.BaseRegisterRequest;
import com.medflow.userservice.entity.Role;
import com.medflow.userservice.entity.User;

public interface ProfileStrategy {
    void createProfile(User user, BaseRegisterRequest request);
    Role getRole();
}

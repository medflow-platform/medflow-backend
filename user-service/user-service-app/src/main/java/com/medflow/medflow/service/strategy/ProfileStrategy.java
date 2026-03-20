package com.medflow.medflow.service.strategy;

import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.entity.Role;
import com.medflow.medflow.entity.User;

public interface ProfileStrategy {
    void createProfile(User user, BaseRegisterRequest request);
    Role getRole();
}

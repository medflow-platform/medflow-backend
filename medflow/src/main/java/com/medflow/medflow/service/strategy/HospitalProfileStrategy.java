package com.medflow.medflow.service.strategy;

import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.dto.RegisterHospitalRequest;
import com.medflow.medflow.entity.HospitalProfile;
import com.medflow.medflow.entity.Role;
import com.medflow.medflow.entity.User;
import org.springframework.stereotype.Component;

@Component
public class HospitalProfileStrategy implements ProfileStrategy {
    @Override
    public void createProfile(User user, BaseRegisterRequest request) {
        RegisterHospitalRequest hospitalRequest = (RegisterHospitalRequest) request;
        var profile = HospitalProfile.builder()
                .user(user)
                .name(hospitalRequest.getName())
                .registrationNumber(hospitalRequest.getRegistrationNumber())
                .address(hospitalRequest.getAddress())
                .phone(hospitalRequest.getPhone())
                .email(hospitalRequest.getEmail())
                .type(hospitalRequest.getHospitalType())
                .capacity(hospitalRequest.getCapacity())
                .build();
        user.setHospitalProfile(profile);
    }

    @Override
    public Role getRole() {
        return Role.HOSPITAL;
    }
}

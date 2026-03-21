package com.medflow.userservice.service.strategy;

import com.medflow.userservice.dto.BaseRegisterRequest;
import com.medflow.userservice.dto.RegisterHospitalRequest;
import com.medflow.userservice.entity.HospitalProfile;
import com.medflow.userservice.entity.Role;
import com.medflow.userservice.entity.User;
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
                .isverifiedByAdmin(false)
                .build();
        user.setHospitalProfile(profile);
    }

    @Override
    public Role getRole() {
        return Role.HOSPITAL;
    }
}

package com.medflow.userservice.service;

import com.medflow.userservice.dto.AuthenticationRequest;
import com.medflow.userservice.dto.AuthenticationResponse;
import com.medflow.userservice.dto.BaseRegisterRequest;
import com.medflow.userservice.entity.*;
import com.medflow.userservice.repository.UserRepository;
import com.medflow.userservice.security.JwtService;
import com.medflow.userservice.service.strategy.ProfileStrategyFactory;
import com.medflow.userservice.service.validation.ValidationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final ProfileStrategyFactory profileStrategyFactory;
    private final ValidationService validationService;

    @Transactional
    public AuthenticationResponse register(BaseRegisterRequest request) {
        // 1. Validate request using modular validation service
        validationService.validate(request);

        // 2. Create User
        Role role = request.getRole() != null ? request.getRole() : Role.PATIENT;
        var user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .phoneNumber(request.getPhoneNumber())
                .role(role)
                .status(UserStatus.ACTIVE)
                .verified(false)
                .build();

        // 3. Create and Link Profile using Strategy Pattern
        profileStrategyFactory.getStrategy(role).createProfile(user, request);

        // 4. Persist everything
        var savedUser = userRepository.save(user);

        // 5. Generate Token
        var jwtToken = jwtService.generateToken(savedUser);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .build();
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );
        var user = userRepository.findByEmail(request.getEmail())
                .orElseThrow();
        var jwtToken = jwtService.generateToken(user);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .build();
    }
}

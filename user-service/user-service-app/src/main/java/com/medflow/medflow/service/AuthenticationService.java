package com.medflow.medflow.service;

import com.medflow.medflow.dto.AuthenticationRequest;
import com.medflow.medflow.dto.AuthenticationResponse;
import com.medflow.medflow.dto.BaseRegisterRequest;
import com.medflow.medflow.entity.*;
import com.medflow.medflow.repository.UserRepository;
import com.medflow.medflow.security.JwtService;
import com.medflow.medflow.service.strategy.ProfileStrategyFactory;
import com.medflow.medflow.service.validation.ValidationService;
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
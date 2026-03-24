package com.medflow.userservice.service;

import com.medflow.userservice.dto.AuthenticationRequest;
import com.medflow.userservice.dto.AuthenticationResponse;
import com.medflow.userservice.dto.BaseUserRequest;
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

import java.util.UUID;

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
    public AuthenticationResponse register(BaseUserRequest request) {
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
                .setupCompleted(true)
                .provider(Provider.LOCAL)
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

    @Transactional
    public AuthenticationResponse googleLogin(String token) {
        // In a real app, verify the token WITH Google API
        // Mock email extraction for demonstration / dev
        String email = extractEmailFromGoogleToken(token);
        
        var userOptional = userRepository.findByEmail(email);
        User user;
        if (userOptional.isPresent()) {
            user = userOptional.get();
        } else {
            // Create a new partial user (setup_completed = 0)
            user = User.builder()
                    .email(email)
                    .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                    .provider(Provider.GOOGLE)
                    .setupCompleted(false)
                    .role(Role.PATIENT) // Default role until setup
                    .status(UserStatus.ACTIVE)
                    .verified(true)
                    .build();
            user = userRepository.save(user);
        }

        user.setLastLoginAt(java.time.LocalDateTime.now());
        userRepository.save(user);

        var jwtToken = jwtService.generateToken(user);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .build();
    }

    @Transactional
    public AuthenticationResponse setupGoogle(BaseUserRequest request) {
        var user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("User with email " + request.getEmail() + " not found"));
        
        if (user.getProvider() != Provider.GOOGLE) {
            throw new IllegalArgumentException("Account was not created via Google");
        }

        // 1. Update basic info and role
        Role role = request.getRole() != null ? request.getRole() : Role.PATIENT;
        user.setRole(role);
        if (request.getPhoneNumber() != null) {
            user.setPhoneNumber(request.getPhoneNumber());
        }
        
        // 2. Create and Link Profile (Modular Profile Strategy)
        profileStrategyFactory.getStrategy(role).createProfile(user, request);
        
        // 3. Mark setup as completed (1)
        user.setSetupCompleted(true);
        userRepository.save(user);

        var jwtToken = jwtService.generateToken(user);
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
        
        user.setLastLoginAt(java.time.LocalDateTime.now());
        userRepository.save(user);

        var jwtToken = jwtService.generateToken(user);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .build();
    }

    private String extractEmailFromGoogleToken(String token) {
        // Mock implementation: if it's a real JWT, we'd decode it.
        // For now, if it contains an @, we'll assume it's the email.
        if (token != null && token.contains("@")) {
            return token;
        }
        // Fallback for dev testing if only a trash token is sent
        return "google_user_" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }
}

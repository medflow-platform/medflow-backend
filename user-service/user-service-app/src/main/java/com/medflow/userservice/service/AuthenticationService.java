package com.medflow.userservice.service;

import com.medflow.userservice.dto.*;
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
    private final com.medflow.userservice.security.GoogleTokenService googleTokenService;

    @Transactional
    public AuthenticationResponse register(BaseUserRequest request) {
        // ... (existing code)
        validationService.validate(request);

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
                .provider(AuthProvider.LOCAL)
                .build();

        profileStrategyFactory.getStrategy(role).createProfile(user, request);

        var savedUser = userRepository.save(user);

        var jwtToken = jwtService.generateToken(savedUser);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .setupCompleted(savedUser.isSetupCompleted())
                .user(mapToUserProfileResponse(savedUser))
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
                .setupCompleted(user.isSetupCompleted())
                .user(mapToUserProfileResponse(user))
                .build();
    }

    @Transactional
    public AuthenticationResponse authenticateGoogle(String idTokenString) {
        try {
            com.google.api.client.googleapis.auth.oauth2.GoogleIdToken idToken = googleTokenService.verify(idTokenString);
            com.google.api.client.googleapis.auth.oauth2.GoogleIdToken.Payload payload = idToken.getPayload();

            String email = payload.getEmail();
            String pictureUrl = (String) payload.get("picture");

            var user = userRepository.findByEmail(email).orElseGet(() -> {
                User newUser = User.builder()
                        .email(email)
                        .password(passwordEncoder.encode(java.util.UUID.randomUUID().toString()))
                        .role(null)
                        .status(UserStatus.ACTIVE)
                        .verified(true)
                        .provider(AuthProvider.GOOGLE)
                        .profilePictureUrl(pictureUrl)
                        .setupCompleted(false)
                        .build();
                
                return userRepository.save(newUser);
            });

            var jwtToken = jwtService.generateToken(user);
            return AuthenticationResponse.builder()
                    .token(jwtToken)
                    .setupCompleted(user.isSetupCompleted())
                    .user(mapToUserProfileResponse(user))
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("Google authentication failed", e);
        }
    }

    @Transactional
    public AuthenticationResponse setupGoogle(String email, SetupGoogleRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.isSetupCompleted()) {
            throw new RuntimeException("Account setup is already completed");
        }

        user.setRole(request.getRole());
        user.setPhoneNumber(request.getPhoneNumber());

        // We need to map SetupGoogleRequest to the format the strategies expect
        // The strategies currently expect BaseUserRequest subclasses.
        // I'll create a helper to map to the appropriate request type.
        BaseUserRequest mappedRequest = mapToRoleRequest(user.getEmail(), request);
        
        profileStrategyFactory.getStrategy(user.getRole()).createProfile(user, mappedRequest);
        
        user.setSetupCompleted(true);
        var savedUser = userRepository.save(user);

        var jwtToken = jwtService.generateToken(savedUser);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .setupCompleted(true)
                .user(mapToUserProfileResponse(savedUser))
                .build();
    }

    private BaseUserRequest mapToRoleRequest(String email, SetupGoogleRequest request) {
        switch (request.getRole()) {
            case PATIENT:
                return PatientRequest.builder()
                        .email(email)
                        .role(Role.PATIENT)
                        .phoneNumber(request.getPhoneNumber())
                        .firstName(request.getFirstName())
                        .lastName(request.getLastName())
                        .dateOfBirth(request.getDateOfBirth())
                        .gender(request.getGender())
                        .bloodType(request.getBloodType())
                        .height(request.getHeight())
                        .weight(request.getWeight())
                        .build();
            case DOCTOR:
                return DoctorRequest.builder()
                        .email(email)
                        .role(Role.DOCTOR)
                        .phoneNumber(request.getPhoneNumber())
                        .firstName(request.getFirstName())
                        .lastName(request.getLastName())
                        .specialization(request.getSpecialization())
                        .licenseNumber(request.getLicenseNumber())
                        .build();
            case LABO:
                return LaboratoryRequest.builder()
                        .email(email)
                        .role(Role.LABO)
                        .phoneNumber(request.getPhoneNumber())
                        .labName(request.getLabName())
                        .registrationNumber(request.getRegistrationNumber())
                        .address(request.getAddress())
                        .servicesOffered(request.getServicesOffered())
                        .build();
            case HOSPITAL:
                return HospitalRequest.builder()
                        .email(email)
                        .role(Role.HOSPITAL)
                        .phoneNumber(request.getPhoneNumber())
                        .name(request.getName())
                        .registrationNumber(request.getRegistrationNumber())
                        .hospitalType(request.getHospitalType() != null && !request.getHospitalType().isEmpty() ? 
                                HospitalProfile.HospitalType.valueOf(request.getHospitalType().toUpperCase()) : null)
                        .capacity(request.getCapacity() != null ? request.getCapacity() : null)
                        .build();
            case INSURANCE:
                return InsuranceRequest.builder()
                        .email(email)
                        .role(Role.INSURANCE)
                        .phoneNumber(request.getPhoneNumber())
                        .companyName(request.getCompanyName())
                        .registrationNumber(request.getRegistrationNumber())
                        .coverageTypes(request.getCoverageTypes())
                        .build();
            default:
                throw new RuntimeException("Unsupported role for Google setup");
        }
    }

    private UserProfileResponse mapToUserProfileResponse(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .role(user.getRole() != null ? user.getRole().name() : null)
                .setupCompleted(user.isSetupCompleted())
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

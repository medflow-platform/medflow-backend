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
import java.time.LocalDate;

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
                .verified(false)
                .provider(AuthProvider.LOCAL)
                .build();

        profileStrategyFactory.getStrategy(role).createProfile(user, request);

        var savedUser = userRepository.save(user);

        var jwtToken = jwtService.generateToken(savedUser);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .user(mapToUserProfileResponse(savedUser))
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
                .user(mapToUserProfileResponse(user))
                .build();
    }

    @Transactional
    public AuthenticationResponse authenticateGoogle(String idTokenString) {
        try {
            com.google.api.client.googleapis.auth.oauth2.GoogleIdToken idToken = googleTokenService.verify(idTokenString);
            com.google.api.client.googleapis.auth.oauth2.GoogleIdToken.Payload payload = idToken.getPayload();

            String email = payload.getEmail();
            String name = (String) payload.get("name");
            String pictureUrl = (String) payload.get("picture");

            var user = userRepository.findByEmail(email).orElseGet(() -> {
                User newUser = User.builder()
                        .email(email)
                        .password(passwordEncoder.encode(java.util.UUID.randomUUID().toString()))
                        .role(Role.PATIENT)
                        .status(UserStatus.ACTIVE)
                        .verified(true)
                        .provider(AuthProvider.GOOGLE)
                        .profilePictureUrl(pictureUrl)
                        .build();
                
                // For Google users, we just create a Patient profile by default if not exists
                PatientRequest patientRequest = PatientRequest.builder()
                        .email(email)
                        .firstName(name != null && name.contains(" ") ? name.split(" ")[0] : name != null ? name : "Google")
                        .lastName(name != null && name.contains(" ") ? name.substring(name.indexOf(" ") + 1) : "User")
                        .phoneNumber("00000000") // Default phone number
                        .role(Role.PATIENT)
                        .dateOfBirth(LocalDate.of(1990, 1, 1)) // Default DOB
                        .gender("Other")
                        .bloodType("Unknown")
                        .height(170.0)
                        .weight(70.0)
                        .build();
                
                profileStrategyFactory.getStrategy(Role.PATIENT).createProfile(newUser, patientRequest);
                
                return userRepository.save(newUser);
            });

            var jwtToken = jwtService.generateToken(user);
            return AuthenticationResponse.builder()
                    .token(jwtToken)
                    .user(mapToUserProfileResponse(user))
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("Google authentication failed", e);
        }
    }

    private UserProfileResponse mapToUserProfileResponse(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();
    }
}

package com.medflow.userservice.service;

import com.medflow.userservice.dto.*;
import com.medflow.userservice.entity.*;
import com.medflow.userservice.repository.UserRepository;
import com.medflow.userservice.service.strategy.UpdateProfileStrategyFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UpdateProfileStrategyFactory updateProfileStrategyFactory;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;

    private static final String STAFF_PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#$%";
    private static final int GENERATED_PASSWORD_LENGTH = 12;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Transactional
    public CreateStaffAccountResponse createStaffAccount(CreateStaffAccountRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        boolean passwordGenerated = request.getPassword() == null || request.getPassword().isBlank();
        String rawPassword;
        if (passwordGenerated) {
            rawPassword = "changeme123";
        } else {
            rawPassword = request.getPassword();
        }

        User savedUser = userRepository.save(User.builder()
                .email(normalizedEmail)
                .password(passwordEncoder.encode(rawPassword))
                .role(Role.USER)
                .status(UserStatus.ACTIVE)
                .setupCompleted(true) // Mark as setup-completed for staff created by admin
                .provider(AuthProvider.LOCAL)
                .verified(false)
                .build());

        return CreateStaffAccountResponse.builder()
                .userId(savedUser.getId())
                .email(savedUser.getEmail())
                .passwordGenerated(passwordGenerated)
                .generatedPassword(passwordGenerated ? rawPassword : null)
                .build();
    }

    @Transactional
    public void deleteInternalUser(UUID id) {
        User user = findUserById(id);
        userRepository.delete(user);
    }

    @Transactional
    public String updateInternalUserEmail(UUID id, String email) {
        User user = findUserById(id);

        String normalizedEmail = email == null ? "" : email.trim().toLowerCase();
        if (normalizedEmail.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required.");
        }

        if (!normalizedEmail.equals(user.getEmail()) && userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        user.setEmail(normalizedEmail);
        return userRepository.save(user).getEmail();
    }

    public BaseUserResponse getPatientProfile(UUID id) {
        User user = findUserById(id);
        if (user.getRole() != Role.PATIENT || user.getPatientProfile() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient profile not found for user ID: " + id);
        }

        PatientProfile profile = user.getPatientProfile();
        return PatientUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .status(user.getStatus())
                .verified(user.isVerified())
                .profilePictureUrl(user.getProfilePictureUrl())
                .setupCompleted(user.isSetupCompleted())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .firstName(profile.getFirstName())
                .lastName(profile.getLastName())
                .dateOfBirth(profile.getDateOfBirth())
                .gender(profile.getGender())
                .bloodType(profile.getBloodType())
                .allergies(profile.getAllergies())
                .chronicDiseases(profile.getChronicDiseases())
                .height(profile.getHeight())
                .weight(profile.getWeight())
                .emergencyContactName(profile.getEmergencyContactName())
                .emergencyContactPhone(profile.getEmergencyContactPhone())
                .insuranceId(profile.getInsuranceId())
                .primaryDoctorId(profile.getPrimaryDoctorId())
                .build();
    }

    public BaseUserResponse getDoctorProfile(UUID id) {
        User user = findUserById(id);
        if (user.getRole() != Role.DOCTOR || user.getDoctorProfile() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor profile not found for user ID: " + id);
        }

        DoctorProfile profile = user.getDoctorProfile();
        return DoctorUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .status(user.getStatus())
                .verified(user.isVerified())
                .profilePictureUrl(user.getProfilePictureUrl())
                .setupCompleted(user.isSetupCompleted())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .firstName(profile.getFirstName())
                .lastName(profile.getLastName())
                .specialization(profile.getSpecialization())
                .licenseNumber(profile.getLicenseNumber())
                .yearsOfExperience(profile.getYearsOfExperience())
                .consultationFee(profile.getConsultationFee())
                .biography(profile.getBiography())
                .hospitalId(profile.getHospitalId())
                .availabilitySchedule(profile.getAvailabilitySchedule())
                .isverifiedByAdmin(profile.getIsverifiedByAdmin())
                .build();
    }

    public BaseUserResponse getLaboratoryProfile(UUID id) {
        User user = findUserById(id);
        if (user.getRole() != Role.LABO || user.getLaboratoryProfile() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Laboratory profile not found for user ID: " + id);
        }

        LaboratoryProfile profile = user.getLaboratoryProfile();
        return LaboratoryUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .status(user.getStatus())
                .verified(user.isVerified())
                .profilePictureUrl(user.getProfilePictureUrl())
                .setupCompleted(user.isSetupCompleted())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .labName(profile.getLabName())
                .registrationNumber(profile.getRegistrationNumber())
                .address(profile.getAddress())
                .accreditation(profile.getAccreditation())
                .openingHours(profile.getOpeningHours())
                .servicesOffered(profile.getServicesOffered())
                .supportedTests(profile.getSupportedTests())
                .isverifiedByAdmin(profile.getIsverifiedByAdmin())
                .build();
    }

    public BaseUserResponse getHospitalProfile(UUID id) {
        User user = findUserById(id);
        if (user.getRole() != Role.HOSPITAL || user.getHospitalProfile() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Hospital profile not found for user ID: " + id);
        }

        HospitalProfile profile = user.getHospitalProfile();
        return HospitalUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .status(user.getStatus())
                .verified(user.isVerified())
                .profilePictureUrl(user.getProfilePictureUrl())
                .setupCompleted(user.isSetupCompleted())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .name(profile.getName())
                .registrationNumber(profile.getRegistrationNumber())
                .address(profile.getAddress())
                .isverifiedByAdmin(profile.getIsverifiedByAdmin())
                .type(profile.getType())
                .build();
    }

    public BaseUserResponse getInsuranceProfile(UUID id) {
        User user = findUserById(id);
        if (user.getRole() != Role.INSURANCE || user.getInsuranceProfile() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Insurance profile not found for user ID: " + id);
        }

        InsuranceProfile profile = user.getInsuranceProfile();
        return InsuranceUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .status(user.getStatus())
                .verified(user.isVerified())
                .profilePictureUrl(user.getProfilePictureUrl())
                .setupCompleted(user.isSetupCompleted())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .companyName(profile.getCompanyName())
                .registrationNumber(profile.getRegistrationNumber())
                .address(profile.getAddress())
                .coverageTypes(profile.getCoverageTypes())
                .claimProcessDescription(profile.getClaimProcessDescription())
                .build();
    }

    public BaseUserResponse getPharmacistProfile(UUID id) {
        User user = findUserById(id);
        if (user.getRole() != Role.PHARMACIST || user.getPharmacistProfile() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacist profile not found for user ID: " + id);
        }

        PharmacistProfile profile = user.getPharmacistProfile();

        return PharmacistUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .status(user.getStatus())
                .verified(user.isVerified())
                .profilePictureUrl(user.getProfilePictureUrl())
                .setupCompleted(user.isSetupCompleted())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .pharmacyName(profile.getPharmacyName())
                .licenseNumber(profile.getLicenseNumber())
                .build();
    }

    public BaseUserResponse getDeliveryAgentProfile(UUID id) {
        User user = findUserById(id);
        if (user.getRole() != Role.DELIVERY_AGENT || user.getDeliveryAgentProfile() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Delivery agent profile not found for user ID: " + id);
        }

        DeliveryAgentProfile profile = user.getDeliveryAgentProfile();

        return DeliveryAgentUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .status(user.getStatus())
                .verified(user.isVerified())
                .profilePictureUrl(user.getProfilePictureUrl())
                .setupCompleted(user.isSetupCompleted())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .name(profile.getName())
                .phone(profile.getPhone())
                .build();
    }

    @Transactional
    public BaseUserResponse updateCurrentUserProfile(User currentUser, BaseUserRequest request) {
        // Always work on a managed entity to ensure nested profile updates are
        // persisted.
        User managedUser = findUserById(currentUser.getId());

        // 1. Update common User fields
        if (request.getEmail() != null && !request.getEmail().equals(managedUser.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already taken");
            }
            managedUser.setEmail(request.getEmail());
        }

        if (request.getPhoneNumber() != null) {
            managedUser.setPhoneNumber(request.getPhoneNumber());
        }

        if (request.getProfilePictureUrl() != null) {
            managedUser.setProfilePictureUrl(request.getProfilePictureUrl());
        }

        // 2. Delegate role-specific updates to strategy
        updateProfileStrategyFactory.getStrategy(managedUser.getRole())
                .updateProfile(managedUser, request);

        // 3. Save and return updated profile
        User updatedUser = userRepository.save(managedUser);
        return getUserProfileById(updatedUser.getId());
    }

    @Transactional
    public BaseUserResponse updateProfileImage(User user, org.springframework.web.multipart.MultipartFile file) {
        String fileUrl = fileStorageService.storeFile(file);
        user.setProfilePictureUrl(fileUrl);
        User updatedUser = userRepository.save(user);
        return getUserProfileById(updatedUser.getId());
    }

    public BaseUserResponse getUserProfileById(UUID id) {
        User user = findUserById(id);
        if (user.getRole() == null) {
            return InitialUserResponse.builder()
                    .id(user.getId())
                    .email(user.getEmail())
                    .phoneNumber(user.getPhoneNumber())
                    .role(null)
                    .status(user.getStatus())
                    .verified(user.isVerified())
                    .setupCompleted(user.isSetupCompleted())
                    .profilePictureUrl(user.getProfilePictureUrl())
                    .createdAt(user.getCreatedAt())
                    .updatedAt(user.getUpdatedAt())
                    .lastLoginAt(user.getLastLoginAt())
                    .build();
        }
        return switch (user.getRole()) {
            case USER, ADMIN -> InitialUserResponse.builder()
                    .id(user.getId())
                    .email(user.getEmail())
                    .phoneNumber(user.getPhoneNumber())
                    .role(user.getRole())
                    .status(user.getStatus())
                    .verified(user.isVerified())
                    .setupCompleted(user.isSetupCompleted())
                    .profilePictureUrl(user.getProfilePictureUrl())
                    .createdAt(user.getCreatedAt())
                    .updatedAt(user.getUpdatedAt())
                    .lastLoginAt(user.getLastLoginAt())
                    .build();
            case PATIENT -> getPatientProfile(id);
            case DOCTOR -> getDoctorProfile(id);
            case LABO -> getLaboratoryProfile(id);
            case HOSPITAL -> getHospitalProfile(id);
            case INSURANCE -> getInsuranceProfile(id);
            case PHARMACIST -> getPharmacistProfile(id);
            case DELIVERY_AGENT -> getDeliveryAgentProfile(id);
        };
    }

    public BaseUserResponse getUserProfileByRoleAndId(String roleStr, UUID id) {
        User user = findUserById(id);
        Role role;
        try {
            role = Role.valueOf(roleStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role: " + roleStr);
        }

        return switch (role) {
            case USER, ADMIN -> InitialUserResponse.builder()
                    .id(user.getId())
                    .email(user.getEmail())
                    .phoneNumber(user.getPhoneNumber())
                    .role(user.getRole())
                    .status(user.getStatus())
                    .verified(user.isVerified())
                    .setupCompleted(user.isSetupCompleted())
                    .profilePictureUrl(user.getProfilePictureUrl())
                    .createdAt(user.getCreatedAt())
                    .updatedAt(user.getUpdatedAt())
                    .lastLoginAt(user.getLastLoginAt())
                    .build();
            case PATIENT -> getPatientProfile(id);
            case DOCTOR -> getDoctorProfile(id);
            case LABO -> getLaboratoryProfile(id);
            case HOSPITAL -> getHospitalProfile(id);
            case INSURANCE -> getInsuranceProfile(id);
            case PHARMACIST -> getPharmacistProfile(id);
            case DELIVERY_AGENT -> getDeliveryAgentProfile(id);
        };
    }

    private String generateSecurePassword() {
        StringBuilder passwordBuilder = new StringBuilder();
        for (int i = 0; i < GENERATED_PASSWORD_LENGTH; i++) {
            int index = SECURE_RANDOM.nextInt(STAFF_PASSWORD_CHARS.length());
            passwordBuilder.append(STAFF_PASSWORD_CHARS.charAt(index));
        }
        return passwordBuilder.toString();
    }

    private User findUserById(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found with ID: " + id));
    }
}

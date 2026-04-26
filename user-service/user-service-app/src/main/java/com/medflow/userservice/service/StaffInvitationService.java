package com.medflow.userservice.service;

import com.medflow.userservice.dto.ActivateStaffAccountRequest;
import com.medflow.userservice.dto.ActivationActionResponse;
import com.medflow.userservice.dto.ActivationTokenValidationResponse;
import com.medflow.userservice.entity.StaffActivationToken;
import com.medflow.userservice.entity.User;
import com.medflow.userservice.entity.UserStatus;
import com.medflow.userservice.repository.StaffActivationTokenRepository;
import com.medflow.userservice.repository.UserRepository;
import com.medflow.userservice.service.integration.HospitalProvisioningClient;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class StaffInvitationService {

    private final StaffActivationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final HospitalProvisioningClient hospitalProvisioningClient;

    @Value("${app.staff-invitation.frontend-public-url:http://localhost:4200}")
    private String frontendPublicUrl;

    @Value("${app.staff-invitation.token-expiration-hours:24}")
    private long tokenExpirationHours;

    @Value("${app.staff-invitation.mail-from:noreply@medflow.local}")
    private String invitationFromEmail;

    @Transactional
    public StaffActivationToken createInvitation(User user) {
        invalidateOpenTokens(user);

        StaffActivationToken token = StaffActivationToken.builder()
                .token(generateTokenValue())
                .user(user)
                .createdAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusHours(Math.max(1, tokenExpirationHours)))
                .used(false)
                .build();

        return tokenRepository.save(token);
    }

    @Transactional
    public StaffActivationToken sendInvitation(User user, String firstName, String lastName, String staffRole) {
        StaffActivationToken token = createInvitation(user);
        String activationLink = buildActivationLink(token.getToken());

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(invitationFromEmail);
            helper.setTo(user.getEmail());
            helper.setSubject("Activate your MedFlow staff account");
            helper.setText(buildInvitationHtml(firstName, lastName, staffRole, activationLink, token.getExpiresAt()),
                    true);
            mailSender.send(message);
            log.info("Sent staff invitation email to {}", user.getEmail());
        } catch (MailException | jakarta.mail.MessagingException ex) {
            log.warn("Unable to send invitation email to {}. Activation link: {}", user.getEmail(), activationLink);
            log.debug("Mail delivery failure", ex);
        }

        return token;
    }

    @Transactional(readOnly = true)
    public ActivationTokenValidationResponse validateToken(String rawToken) {
        StaffActivationToken token = getTokenOrThrow(rawToken);

        if (token.isUsed()) {
            return ActivationTokenValidationResponse.builder()
                    .valid(false)
                    .code("ALREADY_USED")
                    .message("This invitation link was already used.")
                    .build();
        }

        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            return ActivationTokenValidationResponse.builder()
                    .valid(false)
                    .code("EXPIRED")
                    .message("This invitation link has expired.")
                    .expiresAt(token.getExpiresAt())
                    .build();
        }

        User user = token.getUser();
        if (user.getStatus() == UserStatus.ACTIVE) {
            return ActivationTokenValidationResponse.builder()
                    .valid(false)
                    .code("ALREADY_ACTIVE")
                    .message("This account is already active.")
                    .email(user.getEmail())
                    .firstName(user.getFirstName())
                    .lastName(user.getLastName())
                    .build();
        }

        return ActivationTokenValidationResponse.builder()
                .valid(true)
                .code("VALID")
                .message("Invitation token is valid.")
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .expiresAt(token.getExpiresAt())
                .build();
    }

    @Transactional
    public ActivationActionResponse activateAccount(ActivateStaffAccountRequest request) {
        ActivationTokenValidationResponse validation = validateToken(request.getToken());
        if (!validation.isValid()) {
            throw new ResponseStatusException(mapValidationCodeToStatus(validation.getCode()), validation.getMessage());
        }

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password and confirm password do not match.");
        }

        StaffActivationToken token = getTokenOrThrow(request.getToken());
        User user = token.getUser();

        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setStatus(UserStatus.ACTIVE);
        user.setSetupCompleted(true);
        user.setUsingDefaultPassword(false);
        user.setVerified(true);
        userRepository.save(user);

        token.setUsed(true);
        token.setUsedAt(LocalDateTime.now());
        tokenRepository.save(token);

        try {
            hospitalProvisioningClient.updateStaffDefaultPasswordFlag(user.getId(), false);
        } catch (Exception ex) {
            log.debug("Failed to sync hospital staff default-password flag for userId={}", user.getId(), ex);
        }

        return ActivationActionResponse.builder()
                .message("Your account is now active. You can log in.")
                .build();
    }

    @Transactional
    public ActivationActionResponse resendInvitation(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));

        if (user.getStatus() == UserStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User is already active.");
        }

        user.setStatus(UserStatus.PENDING_ACTIVATION);
        userRepository.save(user);

        sendInvitation(user, user.getFirstName(), user.getLastName(), null);

        return ActivationActionResponse.builder()
                .message("Invitation email has been resent.")
                .build();
    }

    private StaffActivationToken getTokenOrThrow(String rawToken) {
        String tokenValue = rawToken == null ? "" : rawToken.trim();
        if (tokenValue.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token is required.");
        }

        return tokenRepository.findByToken(tokenValue)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid invitation token."));
    }

    private HttpStatus mapValidationCodeToStatus(String code) {
        if ("ALREADY_ACTIVE".equals(code) || "ALREADY_USED".equals(code)) {
            return HttpStatus.CONFLICT;
        }
        if ("EXPIRED".equals(code)) {
            return HttpStatus.GONE;
        }
        return HttpStatus.BAD_REQUEST;
    }

    private void invalidateOpenTokens(User user) {
        tokenRepository.findByUserAndUsedFalse(user)
                .forEach(existing -> {
                    existing.setUsed(true);
                    existing.setUsedAt(LocalDateTime.now());
                });
    }

    private String buildActivationLink(String token) {
        String baseUrl = frontendPublicUrl == null ? "http://localhost:4200" : frontendPublicUrl.trim();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + "/activate?token=" + token;
    }

    private String generateTokenValue() {
        return UUID.randomUUID() + "-" + UUID.randomUUID();
    }

    private String buildInvitationHtml(String firstName, String lastName, String staffRole, String activationLink,
            LocalDateTime expiresAt) {
        String displayName = ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
        String greetingName = displayName.isBlank() ? "there" : displayName;
        String roleLine = (staffRole == null || staffRole.isBlank()) ? ""
                : "<p><strong>Role:</strong> " + staffRole + "</p>";

        return """
                <div style=\"font-family: Arial, sans-serif; color: #0f172a; line-height: 1.5;\">
                  <h2 style=\"margin-bottom: 8px;\">Welcome to MedFlow</h2>
                  <p>Hello %s,</p>
                  <p>Your staff account has been created. Use the button below to activate your account and set your password.</p>
                  %s
                  <p style=\"margin: 20px 0;\">
                    <a href=\"%s\" style=\"background: #0284c7; color: #ffffff; text-decoration: none; padding: 10px 18px; border-radius: 6px; display: inline-block;\">Activate Account</a>
                  </p>
                  <p>This link expires on <strong>%s</strong> and can only be used once.</p>
                  <p>If the button does not work, copy and paste this URL into your browser:</p>
                  <p><a href=\"%s\">%s</a></p>
                </div>
                """
                .formatted(greetingName, roleLine, activationLink, expiresAt, activationLink, activationLink);
    }
}

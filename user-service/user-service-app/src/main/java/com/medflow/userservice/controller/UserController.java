package com.medflow.userservice.controller;

import com.medflow.userservice.dto.BaseUserResponse;
import com.medflow.userservice.dto.UserProfileResponse;
import com.medflow.userservice.entity.User;
import com.medflow.userservice.entity.UserStatus;
import com.medflow.userservice.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@lombok.extern.slf4j.Slf4j
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> me(@AuthenticationPrincipal User user) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User account is not active");
        }

        return ResponseEntity.ok(UserProfileResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .role(user.getRole().name())
                .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BaseUserResponse> getUserById(@PathVariable UUID id) {
        log.debug("Received request to get user by ID: {}", id);
        try {
            BaseUserResponse response = userService.getUserProfileById(id);
            log.debug("Successfully retrieved profile for user ID: {}", id);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error retrieving user profile for ID {}: {}", id, e.getMessage());
            throw e;
        }
    }

    @GetMapping("/{role}/{id}")
    public ResponseEntity<BaseUserResponse> getUserByRoleAndId(@PathVariable String role, @PathVariable UUID id) {
        return ResponseEntity.ok(userService.getUserProfileByRoleAndId(role, id));
    }
}

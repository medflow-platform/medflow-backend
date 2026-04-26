package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.AdminUserResponse;
import com.medflow.hospitalservice.dto.CreateAdminUserRequest;
import com.medflow.hospitalservice.dto.UpdateAdminUserRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.client.RestTemplate;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AdminUsersManagementService {

    @Value("${user.service.base-url:http://localhost:8080}")
    private String userServiceBaseUrl;

    private final RestTemplate restTemplate;

    public AdminUsersManagementService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public List<AdminUserResponse> getAllUsers() {
        try {
            String url = userServiceBaseUrl + "/api/v1/users";
            ResponseEntity<AdminUserResponse[]> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    authEntity(),
                    AdminUserResponse[].class);
            return response.getBody() != null ? Arrays.asList(response.getBody()) : Collections.emptyList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public AdminUserResponse getUserById(UUID userId) {
        try {
            String url = userServiceBaseUrl + "/api/v1/users/" + userId;
            ResponseEntity<AdminUserResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    authEntity(),
                    AdminUserResponse.class);
            return response.getBody();
        } catch (Exception e) {
            throw new RuntimeException("User not found: " + userId);
        }
    }

    public AdminUserResponse createUser(CreateAdminUserRequest request) {
        try {
            String url = userServiceBaseUrl + "/api/v1/users";
            HttpEntity<CreateAdminUserRequest> entity = authEntity(request);
            ResponseEntity<AdminUserResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    AdminUserResponse.class);
            return response.getBody();
        } catch (Exception e) {
            throw new RuntimeException("Failed to create user: " + e.getMessage());
        }
    }

    public AdminUserResponse updateUser(UUID userId, UpdateAdminUserRequest request) {
        try {
            String url = userServiceBaseUrl + "/api/v1/users/" + userId;
            HttpEntity<UpdateAdminUserRequest> entity = authEntity(request);
            ResponseEntity<AdminUserResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.PUT,
                    entity,
                    AdminUserResponse.class);
            return response.getBody();
        } catch (Exception e) {
            throw new RuntimeException("Failed to update user: " + e.getMessage());
        }
    }

    public void deleteUser(UUID userId) {
        try {
            String url = userServiceBaseUrl + "/api/v1/users/" + userId;
            restTemplate.exchange(url, HttpMethod.DELETE, authEntity(), Void.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete user: " + e.getMessage());
        }
    }

    public AdminUserResponse changeUserStatus(UUID userId, String newStatus) {
        try {
            // For now, we update the user with the new status
            UpdateAdminUserRequest request = UpdateAdminUserRequest.builder()
                    .status(newStatus)
                    .build();
            return updateUser(userId, request);
        } catch (Exception e) {
            throw new RuntimeException("Failed to change user status: " + e.getMessage());
        }
    }

    private <T> HttpEntity<T> authEntity(T body) {
        HttpHeaders headers = new HttpHeaders();

        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest request = attrs.getRequest();
            String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authorization != null && !authorization.isBlank()) {
                headers.set(HttpHeaders.AUTHORIZATION, authorization);
            }
        }

        return new HttpEntity<>(body, headers);
    }

    private HttpEntity<Void> authEntity() {
        return authEntity(null);
    }
}

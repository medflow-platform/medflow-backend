package com.medflow.hospitalservice.security;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JwtClaimsExtractor {

    private final JwtUtil jwtUtil;

    public UUID getHospitalId() {
        String token = getTokenFromRequest();
        if (token == null) {
            return null;
        }

        String hospitalIdStr = jwtUtil.extractClaim(token, claims -> (String) claims.get("hospitalId"));
        if (hospitalIdStr == null || hospitalIdStr.isBlank()) {
            return null;
        }

        try {
            return UUID.fromString(hospitalIdStr);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public UUID getUserId() {
        String token = getTokenFromRequest();
        if (token == null) {
            return null;
        }

        String subject = jwtUtil.extractUserId(token);
        if (subject == null || subject.isBlank()) {
            return null;
        }

        try {
            return UUID.fromString(subject);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public String getStaffRole() {
        String token = getTokenFromRequest();
        if (token == null) {
            return null;
        }
        return jwtUtil.extractClaim(token, claims -> (String) claims.get("staffRole"));
    }

    public String getSystemRole() {
        String token = getTokenFromRequest();
        if (token == null) {
            return null;
        }
        return jwtUtil.extractRole(token);
    }

    public String getEmail() {
        String token = getTokenFromRequest();
        if (token == null) {
            return null;
        }
        return jwtUtil.extractClaim(token, claims -> (String) claims.get("email"));
    }

    public void validateHospitalId(UUID hospitalId) {
        UUID jwtHospitalId = getHospitalId();
        if (jwtHospitalId == null || !jwtHospitalId.equals(hospitalId)) {
            throw new SecurityException("Hospital ID mismatch or not found in token. Access denied.");
        }
    }

    public boolean hasStaffRole(String role) {
        String userRole = getStaffRole();
        return userRole != null && userRole.equals(role);
    }

    public boolean hasSystemRole(String role) {
        String userRole = getSystemRole();
        return userRole != null && userRole.equals(role);
    }

    private String getTokenFromRequest() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return null;
            }

            HttpServletRequest request = attrs.getRequest();
            String authHeader = request.getHeader("Authorization");

            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                return authHeader.substring(7);
            }
        } catch (IllegalStateException e) {
            return null;
        }

        return null;
    }
}
